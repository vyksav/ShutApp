package com.example.appsleep.domain.model

data class AppUsageSnapshot(
    val packageName: String,
    val isForeground: Boolean,
    val lastTimeUsedAt: Long?,
    val lastForegroundAt: Long?,
    val lastBackgroundAt: Long?
) {
    fun isActiveWithinTolerance(now: Long, toleranceMillis: Long): Boolean {
        if (toleranceMillis <= 0L) {
            return isForeground
        }
        val lastUsed = lastTimeUsedAt ?: return isForeground
        return isForeground || now - lastUsed <= toleranceMillis
    }
}
