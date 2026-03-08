package com.example.appsleep.viewmodel

import com.example.appsleep.data.model.AppInfo
import com.example.appsleep.data.model.ConnectionState

data class MainUiState(
    val isLoadingApps: Boolean = true,
    val installedApps: List<AppInfo> = emptyList(),
    val selectedApp: AppInfo? = null,
    val manualInternetEnabled: Boolean = true,
    val autoBlockWhenInactive: Boolean = false,
    val inactivityToleranceSeconds: Int = 15,
    val runtimeState: ConnectionState = ConnectionState(),
    val isVpnPermissionGranted: Boolean = false,
    val isUsageAccessGranted: Boolean = false,
    val isNotificationPermissionGranted: Boolean = true,
    val errorMessage: String? = null
)
