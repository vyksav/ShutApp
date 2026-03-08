package com.example.appsleep.data.model

data class ConnectionState(
    val selectedAppPackage: String? = null,
    val selectedAppName: String? = null,
    val isServiceRunning: Boolean = false,
    val isVpnTunnelActive: Boolean = false,
    val isAppActive: Boolean = false,
    val isInternetBlocked: Boolean = false,
    val reason: String = "Servicio detenido",
    val lastEvaluatedAt: Long? = null
)
