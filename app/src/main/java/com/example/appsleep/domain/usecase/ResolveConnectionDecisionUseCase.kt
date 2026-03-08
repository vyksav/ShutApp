package com.example.appsleep.domain.usecase

import com.example.appsleep.data.model.AppControlSettings
import com.example.appsleep.domain.model.AppUsageSnapshot
import com.example.appsleep.domain.model.ConnectionDecision

class ResolveConnectionDecisionUseCase {

    operator fun invoke(
        settings: AppControlSettings,
        usageSnapshot: AppUsageSnapshot?,
        hasUsageAccess: Boolean,
        now: Long = System.currentTimeMillis()
    ): ConnectionDecision {
        val toleranceMillis = 0L

        if (!settings.manualInternetEnabled) {
            return ConnectionDecision(
                shouldBlockInternet = true,
                isAppActive = usageSnapshot?.isForeground ?: false,
                reason = "Desconexión completa activada"
            )
        }

        if (!settings.autoBlockWhenInactive) {
            return ConnectionDecision(
                shouldBlockInternet = false,
                isAppActive = usageSnapshot?.isForeground ?: false,
                reason = "Conexión normal"
            )
        }

        if (!hasUsageAccess) {
            return ConnectionDecision(
                shouldBlockInternet = false,
                isAppActive = false,
                reason = "Falta acceso de uso para desconexión parcial"
            )
        }

        val isActive = usageSnapshot?.isActiveWithinTolerance(now, toleranceMillis) == true
        return if (isActive) {
            ConnectionDecision(
                shouldBlockInternet = false,
                isAppActive = true,
                reason = "Desconexión parcial: app en primer plano"
            )
        } else {
            ConnectionDecision(
                shouldBlockInternet = true,
                isAppActive = false,
                reason = "Desconexión parcial: app fuera de primer plano"
            )
        }
    }
}
