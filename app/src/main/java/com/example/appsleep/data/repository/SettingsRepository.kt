package com.example.appsleep.data.repository

import android.content.Context
import com.example.appsleep.data.model.AppControlSettings
import com.example.appsleep.data.store.AppPreferencesDataStore
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppControlSettings>

    suspend fun updateSelectedApp(packageName: String?, appName: String?)
    suspend fun updateManualInternetEnabled(enabled: Boolean)
    suspend fun updateAutoBlockWhenInactive(enabled: Boolean)
    suspend fun updateInactivityToleranceSeconds(seconds: Int)
}

class SettingsRepositoryImpl(context: Context) : SettingsRepository {

    private val dataStore = AppPreferencesDataStore(context)

    override val settings: Flow<AppControlSettings> = dataStore.settings

    override suspend fun updateSelectedApp(packageName: String?, appName: String?) {
        dataStore.updateSelectedApp(packageName, appName)
    }

    override suspend fun updateManualInternetEnabled(enabled: Boolean) {
        dataStore.updateManualInternetEnabled(enabled)
    }

    override suspend fun updateAutoBlockWhenInactive(enabled: Boolean) {
        dataStore.updateAutoBlockWhenInactive(enabled)
    }

    override suspend fun updateInactivityToleranceSeconds(seconds: Int) {
        dataStore.updateInactivityToleranceSeconds(seconds)
    }
}
