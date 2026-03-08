package com.example.appsleep.data.store

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.appsleep.data.model.AppControlSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private const val DATASTORE_NAME = "app_control_settings"

private val Context.appControlDataStore by preferencesDataStore(name = DATASTORE_NAME)

class AppPreferencesDataStore(private val context: Context) {

    private object Keys {
        val SelectedAppPackage = stringPreferencesKey("selected_app_package")
        val SelectedAppName = stringPreferencesKey("selected_app_name")
        val ManualInternetEnabled = booleanPreferencesKey("manual_internet_enabled")
        val AutoBlockWhenInactive = booleanPreferencesKey("auto_block_when_inactive")
        val InactivityToleranceSeconds = intPreferencesKey("inactivity_tolerance_seconds")
    }

    val settings: Flow<AppControlSettings> = context.appControlDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences -> preferences.toSettings() }

    suspend fun updateSelectedApp(packageName: String?, appName: String?) {
        context.appControlDataStore.edit { preferences ->
            preferences.setOrRemove(Keys.SelectedAppPackage, packageName)
            preferences.setOrRemove(Keys.SelectedAppName, appName)
        }
    }

    suspend fun updateManualInternetEnabled(enabled: Boolean) {
        context.appControlDataStore.edit { preferences ->
            preferences[Keys.ManualInternetEnabled] = enabled
        }
    }

    suspend fun updateAutoBlockWhenInactive(enabled: Boolean) {
        context.appControlDataStore.edit { preferences ->
            preferences[Keys.AutoBlockWhenInactive] = enabled
        }
    }

    suspend fun updateInactivityToleranceSeconds(seconds: Int) {
        context.appControlDataStore.edit { preferences ->
            preferences[Keys.InactivityToleranceSeconds] = seconds.coerceIn(5, 300)
        }
    }

    private fun Preferences.toSettings(): AppControlSettings {
        return AppControlSettings(
            selectedAppPackage = this[Keys.SelectedAppPackage],
            selectedAppName = this[Keys.SelectedAppName],
            manualInternetEnabled = this[Keys.ManualInternetEnabled] ?: true,
            autoBlockWhenInactive = this[Keys.AutoBlockWhenInactive] ?: false,
            inactivityToleranceSeconds = this[Keys.InactivityToleranceSeconds] ?: 15
        )
    }

    private fun MutablePreferences.setOrRemove(key: Preferences.Key<String>, value: String?) {
        if (value.isNullOrBlank()) {
            remove(key)
        } else {
            this[key] = value
        }
    }
}
