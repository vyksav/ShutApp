package com.example.appsleep.service.vpn

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.util.Log
import com.example.appsleep.ShutAppApplication
import com.example.appsleep.data.model.ConnectionState
import com.example.appsleep.service.notification.NotificationHelper
import com.example.appsleep.service.usage.UsageAccessHelper
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class AppControlVpnService : VpnService() {

    private val serviceExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e(TAG, "Uncaught error in AppControlVpnService", throwable)
        updateState(
            runtimeState.value.copy(
                isServiceRunning = false,
                isVpnTunnelActive = false,
                isInternetBlocked = false,
                reason = "El servicio encontró un error y se detuvo"
            )
        )
        stopSelf()
    }

    private val serviceScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate + serviceExceptionHandler
    )

    private val appContainer by lazy { (application as ShutAppApplication).appContainer }
    private val settingsRepository by lazy { appContainer.settingsRepository }
    private val notificationHelper by lazy { appContainer.notificationHelper }
    private val appUsageMonitor by lazy { appContainer.appUsageMonitor }
    private val resolveConnectionDecisionUseCase by lazy { appContainer.resolveConnectionDecisionUseCase }

    private lateinit var blockingVpnTunnel: BlockingVpnTunnel
    private var monitorJob: Job? = null
    @Volatile
    private var isStopping = false

    override fun onCreate() {
        super.onCreate()
        blockingVpnTunnel = BlockingVpnTunnel(this, serviceScope)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopFromUser()
                stopSelf()
                return Service.START_NOT_STICKY
            }

            else -> {
                isStopping = false
                startInForeground(
                    runtimeState.value.copy(
                        isServiceRunning = true,
                        reason = "Inicializando control de red"
                    )
                )
                startMonitoringLoop()
            }
        }

        return Service.START_STICKY
    }

    override fun onDestroy() {
        isStopping = true
        runBlocking {
            blockingVpnTunnel.stopBlocking()
        }
        monitorJob?.cancel()
        monitorJob = null
        stopForegroundAndNotification()
        runtimeState.value = ConnectionState(
            isServiceRunning = false,
            isVpnTunnelActive = false,
            isInternetBlocked = false,
            reason = "Servicio detenido"
        )
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onRevoke() {
        updateState(
            runtimeState.value.copy(
                isServiceRunning = false,
                isVpnTunnelActive = false,
                isInternetBlocked = false,
                reason = "Permiso VPN revocado"
            )
        )
        stopSelf()
    }

    private fun startMonitoringLoop() {
        if (monitorJob?.isActive == true) {
            return
        }

        monitorJob = serviceScope.launch {
            settingsRepository.settings.collectLatest { settings ->
                while (isActive && !isStopping) {
                    try {
                        val selectedPackage = settings.selectedAppPackage
                        if (selectedPackage.isNullOrBlank()) {
                            blockingVpnTunnel.stopBlocking()
                            updateState(
                                ConnectionState(
                                    isServiceRunning = true,
                                    selectedAppName = settings.selectedAppName,
                                    selectedAppPackage = selectedPackage,
                                    isVpnTunnelActive = false,
                                    isAppActive = false,
                                    isInternetBlocked = false,
                                    reason = "Seleccioná una app para monitorear",
                                    lastEvaluatedAt = System.currentTimeMillis()
                                )
                            )
                            delay(POLL_INTERVAL_MILLIS)
                            continue
                        }

                        val hasUsageAccess = UsageAccessHelper.hasUsageAccess(this@AppControlVpnService)
                        val usageSnapshot = if (hasUsageAccess) {
                            appUsageMonitor.getSnapshot(selectedPackage)
                        } else {
                            null
                        }

                        val decision = resolveConnectionDecisionUseCase(
                            settings = settings,
                            usageSnapshot = usageSnapshot,
                            hasUsageAccess = hasUsageAccess
                        )

                        val tunnelActive = if (decision.shouldBlockInternet) {
                            blockingVpnTunnel.startBlocking(selectedPackage)
                        } else {
                            blockingVpnTunnel.stopBlocking()
                            false
                        }

                        val state = ConnectionState(
                            selectedAppName = settings.selectedAppName,
                            selectedAppPackage = selectedPackage,
                            isServiceRunning = true,
                            isVpnTunnelActive = tunnelActive,
                            isAppActive = decision.isAppActive,
                            isInternetBlocked = decision.shouldBlockInternet && tunnelActive,
                            reason = when {
                                decision.shouldBlockInternet && !tunnelActive ->
                                    "Se pidió bloqueo, pero la VPN no pudo establecerse"

                                else -> decision.reason
                            },
                            lastEvaluatedAt = System.currentTimeMillis()
                        )

                        updateState(state)
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (throwable: Throwable) {
                        Log.e(TAG, "Monitoring iteration failed", throwable)
                        blockingVpnTunnel.stopBlocking()
                        updateState(
                            runtimeState.value.copy(
                                isServiceRunning = true,
                                isVpnTunnelActive = false,
                                isInternetBlocked = false,
                                reason = "Se recuperó de un error interno; reintentando"
                            )
                        )
                    }

                    delay(POLL_INTERVAL_MILLIS)
                }
            }
        }
    }

    private fun stopFromUser() {
        isStopping = true
        monitorJob?.cancel()
        monitorJob = null
        runBlocking {
            blockingVpnTunnel.stopBlocking()
        }
        runtimeState.value = runtimeState.value.copy(
            isServiceRunning = false,
            isVpnTunnelActive = false,
            isInternetBlocked = false,
            reason = "Servicio detenido por el usuario",
            lastEvaluatedAt = System.currentTimeMillis()
        )
    }

    private fun startInForeground(state: ConnectionState) {
        val notification = notificationHelper.buildServiceNotification(state)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NotificationHelper.NOTIFICATION_ID, notification)
        }
        updateState(state)
    }

    private fun updateState(state: ConnectionState) {
        runtimeState.value = state
        notificationHelper.notify(state)
    }

    @Suppress("DEPRECATION")
    private fun stopForegroundAndNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            stopForeground(true)
        }
        notificationHelper.cancel()
    }

    companion object {
        private const val ACTION_START = "app.shutapp.action.START_VPN_CONTROL"
        private const val ACTION_STOP = "app.shutapp.action.STOP_VPN_CONTROL"
        private const val POLL_INTERVAL_MILLIS = 2_000L
        private const val TAG = "AppControlVpnService"

        private val runtimeState = MutableStateFlow(ConnectionState())

        fun observeRuntimeState() = runtimeState.asStateFlow()

        fun createStartIntent(context: Context): Intent {
            return Intent(context, AppControlVpnService::class.java).setAction(ACTION_START)
        }

        fun createStopIntent(context: Context): Intent {
            return Intent(context, AppControlVpnService::class.java).setAction(ACTION_STOP)
        }

        fun requestStop(context: Context) {
            runCatching {
                context.startService(createStopIntent(context))
            }
            context.stopService(Intent(context, AppControlVpnService::class.java))
        }
    }
}
