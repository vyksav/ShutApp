package com.example.appsleep

import android.app.usage.UsageStatsManager
import android.content.Context
import com.example.appsleep.data.repository.InstalledAppsRepository
import com.example.appsleep.data.repository.InstalledAppsRepositoryImpl
import com.example.appsleep.data.repository.SettingsRepository
import com.example.appsleep.data.repository.SettingsRepositoryImpl
import com.example.appsleep.domain.usecase.GetInstalledAppsUseCase
import com.example.appsleep.domain.usecase.ResolveConnectionDecisionUseCase
import com.example.appsleep.service.notification.NotificationHelper
import com.example.appsleep.service.usage.AppUsageMonitor

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val settingsRepository: SettingsRepository = SettingsRepositoryImpl(appContext)
    val installedAppsRepository: InstalledAppsRepository =
        InstalledAppsRepositoryImpl(appContext.packageManager, appContext.packageName)

    val usageStatsManager: UsageStatsManager =
        appContext.getSystemService(UsageStatsManager::class.java)

    val appUsageMonitor = AppUsageMonitor(usageStatsManager)
    val notificationHelper = NotificationHelper(appContext)
    val getInstalledAppsUseCase = GetInstalledAppsUseCase(installedAppsRepository)
    val resolveConnectionDecisionUseCase = ResolveConnectionDecisionUseCase()
}
