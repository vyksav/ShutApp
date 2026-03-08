package com.example.appsleep.service.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.os.Build
import com.example.appsleep.MainActivity
import com.example.appsleep.R
import com.example.appsleep.data.model.ConnectionState
import com.example.appsleep.service.vpn.AppControlVpnService

class NotificationHelper(private val context: Context) {

    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    init {
        createChannelIfNeeded()
    }

    fun buildServiceNotification(state: ConnectionState): Notification {
        val contentTitle = buildTitle(state)
        val contentText = buildText(state)
        val largeIcon = BitmapFactory.decodeResource(context.resources, R.drawable.shutapp_logo)
        val openAppIntent = PendingIntent.getActivity(
            context,
            10,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopServiceIntent = PendingIntent.getService(
            context,
            11,
            AppControlVpnService.createStopIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.shutapp)
            .setLargeIcon(largeIcon)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setSubText(context.getString(R.string.notification_subtext))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(context, R.mipmap.shutapp),
                    "Desactivar",
                    stopServiceIntent
                ).build()
            )
            .build()
    }

    fun notify(state: ConnectionState) {
        notificationManager.notify(NOTIFICATION_ID, buildServiceNotification(state))
    }

    fun cancel() {
        notificationManager.cancel(NOTIFICATION_ID)
    }

    private fun buildTitle(state: ConnectionState): String {
        val appName = state.selectedAppName ?: context.getString(R.string.no_app_selected)
        return context.getString(R.string.notification_title_format, appName)
    }

    private fun buildText(state: ConnectionState): String {
        val internetState = if (state.isInternetBlocked) {
            context.getString(R.string.internet_blocked_short)
        } else {
            context.getString(R.string.internet_allowed_short)
        }
        return "$internetState - ${state.reason}"
    }

    private fun createChannelIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }

        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notification_channel_description)
        }
        notificationManager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "vpn_control_status"
        const val NOTIFICATION_ID = 1001
    }
}
