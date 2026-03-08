package com.example.appsleep.viewmodel

import android.Manifest
import android.app.Application
import android.net.VpnService
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.appsleep.AppContainer
import com.example.appsleep.data.model.AppInfo
import com.example.appsleep.service.usage.UsageAccessHelper
import com.example.appsleep.service.vpn.AppControlVpnService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    application: Application,
    private val appContainer: AppContainer
) : AndroidViewModel(application) {

    private val settingsRepository = appContainer.settingsRepository
    private val getInstalledAppsUseCase = appContainer.getInstalledAppsUseCase

    private val installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    private val isLoadingApps = MutableStateFlow(true)
    private val permissionState = MutableStateFlow(PermissionState())
    private val errorMessage = MutableStateFlow<String?>(null)

    private val baseUiState = combine(
        settingsRepository.settings,
        installedApps,
        isLoadingApps,
        permissionState,
        AppControlVpnService.observeRuntimeState()
    ) { settings, apps, loading, permissions, runtimeState ->
        val selectedApp = apps.firstOrNull { it.packageName == settings.selectedAppPackage }
            ?: settings.selectedAppPackage?.let { packageName ->
                AppInfo(
                    packageName = packageName,
                    appName = settings.selectedAppName ?: packageName
                )
            }

        MainUiState(
            isLoadingApps = loading,
            installedApps = apps,
            selectedApp = selectedApp,
            manualInternetEnabled = settings.manualInternetEnabled,
            autoBlockWhenInactive = settings.autoBlockWhenInactive,
            inactivityToleranceSeconds = settings.inactivityToleranceSeconds,
            runtimeState = runtimeState,
            isVpnPermissionGranted = permissions.isVpnPermissionGranted,
            isUsageAccessGranted = permissions.isUsageAccessGranted,
            isNotificationPermissionGranted = permissions.isNotificationPermissionGranted
        )
    }

    val uiState = combine(baseUiState, errorMessage) { state, error ->
        state.copy(errorMessage = error)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    init {
        refreshInstalledApps()
        refreshPermissions()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            isLoadingApps.value = true
            errorMessage.value = null
            runCatching { getInstalledAppsUseCase() }
                .onSuccess { apps ->
                    installedApps.value = apps
                }
                .onFailure { throwable ->
                    errorMessage.value = throwable.message ?: "No se pudo cargar la lista de apps"
                }
            isLoadingApps.value = false
        }
    }

    fun refreshPermissions() {
        val context = getApplication<Application>()
        permissionState.value = PermissionState(
            isVpnPermissionGranted = VpnService.prepare(context) == null,
            isUsageAccessGranted = UsageAccessHelper.hasUsageAccess(context),
            isNotificationPermissionGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    fun selectApp(appInfo: AppInfo) {
        viewModelScope.launch {
            settingsRepository.updateSelectedApp(appInfo.packageName, appInfo.appName)
        }
    }

    fun setManualInternetEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateManualInternetEnabled(enabled)
        }
    }

    fun setAutoBlockWhenInactive(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateAutoBlockWhenInactive(enabled)
        }
    }

    fun setInactivityToleranceSeconds(seconds: Int) {
        viewModelScope.launch {
            settingsRepository.updateInactivityToleranceSeconds(seconds)
        }
    }

    fun clearErrorMessage() {
        errorMessage.value = null
    }

    companion object {
        fun factory(
            application: Application,
            appContainer: AppContainer
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(application, appContainer) as T
                }
            }
        }
    }

    private data class PermissionState(
        val isVpnPermissionGranted: Boolean = false,
        val isUsageAccessGranted: Boolean = false,
        val isNotificationPermissionGranted: Boolean = true
    )
}
