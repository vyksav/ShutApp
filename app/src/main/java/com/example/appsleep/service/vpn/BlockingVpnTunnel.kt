package com.example.appsleep.service.vpn

import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import com.example.appsleep.MainActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import java.io.FileInputStream
import java.io.IOException

class BlockingVpnTunnel(
    private val service: VpnService,
    private val scope: CoroutineScope
) {

    private var tunnelInterface: ParcelFileDescriptor? = null
    private var drainJob: Job? = null
    private var blockedPackageName: String? = null

    val isActive: Boolean
        get() = tunnelInterface != null

    suspend fun startBlocking(packageName: String): Boolean = withContext(Dispatchers.IO) {
        if (blockedPackageName == packageName && tunnelInterface != null) {
            return@withContext true
        }

        stopBlocking()

        val configureIntent = android.app.PendingIntent.getActivity(
            service,
            20,
            Intent(service, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val newInterface = try {
            service.Builder()
                .setSession("ShutApp Local VPN")
                .setMtu(1_500)
                .setConfigureIntent(configureIntent)
                .addAddress("10.42.0.2", 32)
                .addRoute("0.0.0.0", 0)
                .addAddress("fd00:42:42::2", 128)
                .addRoute("::", 0)
                .apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        setMetered(false)
                    }

                    addAllowedApplication(packageName)
                }
                .establish()
        } catch (_: Exception) {
            null
        }

        if (newInterface == null) {
            blockedPackageName = null
            return@withContext false
        }

        tunnelInterface = newInterface
        blockedPackageName = packageName
        startDrainLoop(newInterface)
        true
    }

    suspend fun stopBlocking() = withContext(Dispatchers.IO) {
        blockedPackageName = null
        val currentInterface = tunnelInterface
        tunnelInterface = null
        val currentDrainJob = drainJob
        drainJob = null
        currentInterface?.close()
        currentDrainJob?.cancel()
        if (currentDrainJob != null) {
            withTimeoutOrNull(STOP_DRAIN_TIMEOUT_MILLIS) {
                currentDrainJob.join()
            }
        }
    }

    private fun startDrainLoop(descriptor: ParcelFileDescriptor) {
        drainJob = scope.launch(Dispatchers.IO) {
            // This deliberately blackholes packets for the selected app.
            // The app is routed into the VPN and packets are read and discarded.
            // To evolve this into a full forwarding VPN later, replace this loop
            // with proper packet parsing and upstream transport handling.
            try {
                FileInputStream(descriptor.fileDescriptor).use { input ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        val bytesRead = input.read(buffer)
                        if (bytesRead < 0) {
                            break
                        }
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: IOException) {
                // Closing the TUN while a blocking read is in progress is expected
                // during fast allow/block transitions; this should not crash the app.
            }
        }
    }

    companion object {
        private const val STOP_DRAIN_TIMEOUT_MILLIS = 750L
    }
}
