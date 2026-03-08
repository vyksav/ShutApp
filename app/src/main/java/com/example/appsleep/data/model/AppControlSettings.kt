package com.example.appsleep.data.model

data class AppControlSettings(
    val selectedAppPackage: String? = null,
    val selectedAppName: String? = null,
    val manualInternetEnabled: Boolean = true,
    val autoBlockWhenInactive: Boolean = false,
    val inactivityToleranceSeconds: Int = 15
)
