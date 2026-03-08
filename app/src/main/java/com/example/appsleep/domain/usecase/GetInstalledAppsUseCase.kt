package com.example.appsleep.domain.usecase

import com.example.appsleep.data.model.AppInfo
import com.example.appsleep.data.repository.InstalledAppsRepository

class GetInstalledAppsUseCase(
    private val installedAppsRepository: InstalledAppsRepository
) {
    suspend operator fun invoke(): List<AppInfo> = installedAppsRepository.getInstalledUserApps()
}
