package com.example.update

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.VakitHavaApp
import java.util.concurrent.TimeUnit

class AppUpdateCheckWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val app = applicationContext as? VakitHavaApp ?: return Result.success()
    val settings = app.container.storage.getAppUpdateSettings()
    if (!settings.autoCheckEnabled || settings.repoUrl.isBlank()) {
      return Result.success()
    }
    app.container.repository.checkForAppUpdate(manual = false)
    return Result.success()
  }

  companion object {
    private const val PERIODIC_WORK_NAME = "huzur_hava_github_update_check"

    fun schedulePeriodic(
      context: Context,
      enabled: Boolean,
      repoConfigured: Boolean,
      intervalHours: Int = 12,
      replaceExisting: Boolean = false,
    ) {
      val workManager = WorkManager.getInstance(context)
      if (!enabled || !repoConfigured) {
        workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
        return
      }
      val clampedHours = intervalHours.coerceIn(6, 72).toLong()
      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()
      val request = PeriodicWorkRequestBuilder<AppUpdateCheckWorker>(clampedHours, TimeUnit.HOURS)
        .setConstraints(constraints)
        .build()
      workManager.enqueueUniquePeriodicWork(
        PERIODIC_WORK_NAME,
        if (replaceExisting) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
        request,
      )
    }
  }
}
