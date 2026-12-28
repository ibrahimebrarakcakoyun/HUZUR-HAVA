package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.model.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class ApkDownloadProgress(
  val downloadedBytes: Long,
  val totalBytes: Long,
) {
  val percent: Int
    get() = if (totalBytes > 0L) ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100) else 0
}

object AppApkInstaller {
  private const val UPDATES_DIR = "updates"
  private const val APK_FILE_NAME = "huzur-hava-update.apk"
  private const val PART_FILE_NAME = "huzur-hava-update.apk.part"

  private val downloadClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(120, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .build()
  }

  fun updatesDir(context: Context): File =
    File(context.cacheDir, UPDATES_DIR).apply { if (!exists()) mkdirs() }

  fun downloadedApkFile(context: Context): File =
    File(updatesDir(context), APK_FILE_NAME)

  fun hasValidDownloadedApk(context: Context): Boolean {
    val file = downloadedApkFile(context)
    if (!file.exists() || file.length() < 1024L) return false
    return isZipMagic(file)
  }

  fun clearCachedApks(context: Context) {
    runCatching {
      updatesDir(context).listFiles()?.forEach { it.delete() }
    }
  }

  fun canRequestPackageInstalls(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.packageManager.canRequestPackageInstalls()
    } else {
      true
    }
  }

  fun openUnknownAppSourcesSettings(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
    return runCatching {
      val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }

  suspend fun downloadApk(
    context: Context,
    downloadUrl: String,
    language: AppLanguage,
    onProgress: (ApkDownloadProgress) -> Unit,
  ): Result<File> = withContext(Dispatchers.IO) {
    val safeUrl = downloadUrl.trim().takeIf { it.startsWith("https://", ignoreCase = true) }
      ?: return@withContext Result.failure(
        IllegalArgumentException(
          language.pick(
            "Geçerli bir kurulum paketi bağlantısı bulunamadı.",
            "No valid installation package link was found.",
          )
        )
      )

    val dir = updatesDir(context)
    val partFile = File(dir, PART_FILE_NAME)
    val finalFile = File(dir, APK_FILE_NAME)
    if (partFile.exists()) partFile.delete()

    runCatching {
      val request = Request.Builder()
        .url(safeUrl)
        .header("User-Agent", "HuzurHava-Android")
        .header("Accept", "application/octet-stream")
        .build()

      downloadClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          throw IllegalStateException(
            language.pick(
              "Güncelleme paketi indirilemedi (HTTP ${response.code}).",
              "Could not download the update package (HTTP ${response.code}).",
            )
          )
        }
        val body = response.body ?: throw IllegalStateException(
          language.pick(
            "Sunucudan boş yanıt alındı.",
            "Received an empty response from the server.",
          )
        )
        val totalBytes = body.contentLength()
        var downloaded = 0L
        var lastEmitMillis = 0L
        val buffer = ByteArray(16 * 1024)

        body.byteStream().use { input ->
          FileOutputStream(partFile).use { output ->
            while (true) {
              coroutineContext.ensureActive()
              val read = input.read(buffer)
              if (read == -1) break
              output.write(buffer, 0, read)
              downloaded += read
              val now = System.currentTimeMillis()
              if (now - lastEmitMillis >= 120L || (totalBytes > 0L && downloaded >= totalBytes)) {
                lastEmitMillis = now
                onProgress(ApkDownloadProgress(downloaded, totalBytes))
              }
            }
            output.flush()
          }
        }

        if (partFile.length() < 1024L || !isZipMagic(partFile)) {
          partFile.delete()
          throw IllegalStateException(
            language.pick(
              "İndirilen dosya geçerli bir kurulum paketi değil.",
              "The downloaded file is not a valid installation package.",
            )
          )
        }

        if (finalFile.exists()) finalFile.delete()
        if (!partFile.renameTo(finalFile)) {
          partFile.copyTo(finalFile, overwrite = true)
          partFile.delete()
        }
        onProgress(ApkDownloadProgress(finalFile.length(), finalFile.length()))
        finalFile
      }
    }.onFailure {
      if (partFile.exists()) partFile.delete()
    }
  }

  fun launchInstaller(
    context: Context,
    apkFile: File,
    language: AppLanguage,
  ): Result<Unit> {
    if (!apkFile.exists() || !isZipMagic(apkFile)) {
      return Result.failure(
        IllegalStateException(
          language.pick(
            "Kurulum dosyası bulunamadı. Lütfen tekrar indirin.",
            "Installer file not found. Please download again.",
          )
        )
      )
    }
    if (!canRequestPackageInstalls(context)) {
      return Result.failure(
        SecurityException(
          language.pick(
            "Kurulum için bu uygulamaya yükleme izni vermelisiniz.",
            "Please allow app installation permission for this app.",
          )
        )
      )
    }
    if (hasSignatureMismatch(context, apkFile)) {
      return Result.failure(
        IllegalStateException(
          language.pick(
            "İmza uyuşmazlığı: yüklü sürüm farklı bir anahtarla imzalanmış. İlk geçişte eski sürümü bir kez kaldırıp yeni paketi kurun; sonraki güncellemeler sorunsuz yüklenir.",
            "Signature mismatch: the installed version was signed with a different key. Uninstall once to install this build; future updates will install smoothly.",
          )
        )
      )
    }
    return runCatching {
      val authority = "${context.packageName}.fileprovider"
      val contentUri = FileProvider.getUriForFile(context, authority, apkFile)
      val installIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(contentUri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(installIntent)
    }
  }

  @Suppress("DEPRECATION")
  private fun hasSignatureMismatch(context: Context, apkFile: File): Boolean {
    return runCatching {
      val pm = context.packageManager
      val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
      } else {
        android.content.pm.PackageManager.GET_SIGNATURES
      }
      val installedInfo = pm.getPackageInfo(context.packageName, flags)
      val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags) ?: return false
      val installedSigs = extractSignatureSet(installedInfo)
      val archiveSigs = extractSignatureSet(archiveInfo)
      installedSigs.isNotEmpty() && archiveSigs.isNotEmpty() && installedSigs != archiveSigs
    }.getOrDefault(false)
  }

  @Suppress("DEPRECATION")
  private fun extractSignatureSet(pkgInfo: android.content.pm.PackageInfo): Set<String> {
    val sigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val signingInfo = pkgInfo.signingInfo ?: return emptySet()
      if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners else signingInfo.signingCertificateHistory
    } else {
      pkgInfo.signatures
    } ?: return emptySet()
    val digest = java.security.MessageDigest.getInstance("SHA-256")
    return sigs.map { sig ->
      digest.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
    }.toSet()
  }

  private fun isZipMagic(file: File): Boolean {
    return runCatching {
      file.inputStream().use { input ->
        val header = ByteArray(2)
        val count = input.read(header)
        count == 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
      }
    }.getOrDefault(false)
  }
}
