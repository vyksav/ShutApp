package com.example.appsleep.service.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.appsleep.service.vpn.AppControlVpnService

class AppControlActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == ACTION_DISABLE_SHUTAPP) {
            AppControlVpnService.requestStop(context)
        }
    }

    companion object {
        const val ACTION_DISABLE_SHUTAPP = "app.shutapp.action.DISABLE_SHUTAPP"
    }
}
