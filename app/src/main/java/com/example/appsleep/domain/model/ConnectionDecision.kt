package com.example.appsleep.domain.model

data class ConnectionDecision(
    val shouldBlockInternet: Boolean,
    val isAppActive: Boolean,
    val reason: String
)
