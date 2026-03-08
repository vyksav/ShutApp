package com.example.appsleep.data.repository

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.appsleep.data.model.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface InstalledAppsRepository {
    suspend fun getInstalledUserApps(): List<AppInfo>
}

class InstalledAppsRepositoryImpl(
    private val packageManager: PackageManager,
    private val ownPackageName: String
) : InstalledAppsRepository {

    override suspend fun getInstalledUserApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val installedApplications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getInstalledApplications(
                PackageManager.ApplicationInfoFlags.of(PackageManager.MATCH_DISABLED_COMPONENTS.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.getInstalledApplications(PackageManager.MATCH_DISABLED_COMPONENTS)
        }

        installedApplications
            .asSequence()
            .mapNotNull { applicationInfo ->
                val packageName = applicationInfo.packageName
                if (packageName == ownPackageName) {
                    return@mapNotNull null
                }

                val isSystemOnly =
                    applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0 &&
                        applicationInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP == 0
                val hasLauncherEntry = packageManager.getLaunchIntentForPackage(packageName) != null

                // Keep user-installed apps and launchable system apps; hide most system internals.
                if (isSystemOnly && !hasLauncherEntry) {
                    return@mapNotNull null
                }

                AppInfo(
                    packageName = packageName,
                    appName = packageManager.getApplicationLabel(applicationInfo)
                        ?.toString()
                        .orEmpty()
                        .ifBlank {
                        packageName
                    }
                )
            }
            .distinctBy { it.packageName }
            .sortedWith(
                compareBy<AppInfo>(
                    { packageManager.getLaunchIntentForPackage(it.packageName) == null },
                    { it.appName.lowercase() }
                )
            )
            .toList()
    }
}
