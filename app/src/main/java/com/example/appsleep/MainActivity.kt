package com.example.appsleep

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.appsleep.service.usage.UsageAccessHelper
import com.example.appsleep.service.vpn.AppControlVpnService
import com.example.appsleep.ui.screen.MainScreen
import com.example.appsleep.ui.theme.ShutAppTheme
import com.example.appsleep.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private enum class PendingMode {
        PARTIAL,
        COMPLETE
    }

    private val appContainer by lazy {
        (application as ShutAppApplication).appContainer
    }

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.factory(application, appContainer)
    }

    private lateinit var vpnPermissionLauncher: ActivityResultLauncher<Intent>
    private lateinit var notificationPermissionLauncher: ActivityResultLauncher<String>

    private var pendingMode: PendingMode? = null
    private var awaitingUsageAccessGrant = false

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setupResultLaunchers()
        enableEdgeToEdge()
        setContent {
            ShutAppTheme(
                darkTheme = true,
                dynamicColor = false
            ) {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                var isPickerVisible by rememberSaveable { mutableStateOf(false) }

                MainScreen(
                    uiState = uiState,
                    onPickAppRequested = { isPickerVisible = true },
                    onDismissPicker = { isPickerVisible = false },
                    isPickerVisible = isPickerVisible,
                    onAppSelected = { app ->
                        viewModel.selectApp(app)
                        isPickerVisible = false
                    },
                    onMasterToggle = { enabled ->
                        if (enabled) {
                            enableConfiguredProtection()
                        } else {
                            disableShutApp()
                        }
                    },
                    onPartialToggle = { enabled ->
                        if (enabled) {
                            enablePartialDisconnection()
                        } else {
                            disablePartialDisconnection()
                        }
                    },
                    onCompleteToggle = { enabled ->
                        if (enabled) {
                            enableCompleteDisconnection()
                        } else {
                            disableCompleteDisconnection()
                        }
                    },
                    onClearError = viewModel::clearErrorMessage
                )
            }
        }
    }

    private fun enableConfiguredProtection() {
        if (!ensureSelectedApp()) {
            return
        }

        val currentState = viewModel.uiState.value
        when {
            !currentState.manualInternetEnabled -> {
                pendingMode = PendingMode.COMPLETE
                awaitingUsageAccessGrant = false
                continuePendingModeActivation()
            }

            currentState.autoBlockWhenInactive -> {
                pendingMode = PendingMode.PARTIAL
                if (!UsageAccessHelper.hasUsageAccess(this)) {
                    awaitingUsageAccessGrant = true
                    showToast("Concedé acceso de uso para usar Desconexión Parcial")
                    startActivity(UsageAccessHelper.createSettingsIntent())
                    return
                }
                continuePendingModeActivation()
            }

            else -> {
                showToast("Elegí un modo de desconexión primero")
            }
        }
    }

    private fun disableShutApp() {
        pendingMode = null
        awaitingUsageAccessGrant = false
        if (viewModel.uiState.value.runtimeState.isServiceRunning) {
            stopVpnControlService()
        } else {
            viewModel.refreshPermissions()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
        if (awaitingUsageAccessGrant) {
            if (UsageAccessHelper.hasUsageAccess(this)) {
                awaitingUsageAccessGrant = false
                continuePendingModeActivation()
            } else {
                awaitingUsageAccessGrant = false
                pendingMode = null
                showToast("No se concedió el acceso de uso")
            }
        }
    }

    private fun enablePartialDisconnection() {
        if (!ensureSelectedApp()) {
            return
        }

        pendingMode = PendingMode.PARTIAL
        viewModel.setManualInternetEnabled(true)
        viewModel.setAutoBlockWhenInactive(true)
        viewModel.setInactivityToleranceSeconds(0)

        if (!UsageAccessHelper.hasUsageAccess(this)) {
            awaitingUsageAccessGrant = true
            showToast("Concedé acceso de uso para usar Desconexión Parcial")
            startActivity(UsageAccessHelper.createSettingsIntent())
            return
        }

        continuePendingModeActivation()
    }

    private fun disablePartialDisconnection() {
        pendingMode = null
        awaitingUsageAccessGrant = false
        viewModel.setAutoBlockWhenInactive(false)
        viewModel.setManualInternetEnabled(true)
        disableShutApp()
    }

    private fun enableCompleteDisconnection() {
        if (!ensureSelectedApp()) {
            return
        }

        pendingMode = PendingMode.COMPLETE
        awaitingUsageAccessGrant = false
        viewModel.setAutoBlockWhenInactive(false)
        viewModel.setManualInternetEnabled(false)
        continuePendingModeActivation()
    }

    private fun disableCompleteDisconnection() {
        pendingMode = null
        awaitingUsageAccessGrant = false
        viewModel.setManualInternetEnabled(true)
        disableShutApp()
    }

    private fun continuePendingModeActivation() {
        val mode = pendingMode ?: return

        if (viewModel.uiState.value.selectedApp == null) {
            pendingMode = null
            awaitingUsageAccessGrant = false
            return
        }

        if (mode == PendingMode.PARTIAL && !UsageAccessHelper.hasUsageAccess(this)) {
            awaitingUsageAccessGrant = true
            startActivity(UsageAccessHelper.createSettingsIntent())
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }

        val prepareIntent = VpnService.prepare(this)
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
            return
        }

        if (!viewModel.uiState.value.runtimeState.isServiceRunning) {
            startVpnControlService()
        } else {
            viewModel.refreshPermissions()
        }

        pendingMode = null
        awaitingUsageAccessGrant = false
    }

    private fun setupResultLaunchers() {
        vpnPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) {
            viewModel.refreshPermissions()
            if (VpnService.prepare(this) == null) {
                if (!viewModel.uiState.value.runtimeState.isServiceRunning) {
                    startVpnControlService()
                }
                pendingMode = null
                awaitingUsageAccessGrant = false
            } else {
                pendingMode = null
                awaitingUsageAccessGrant = false
                showToast("No se concedió el permiso de VPN")
            }
        }

        notificationPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            viewModel.refreshPermissions()
            if (granted) {
                continuePendingModeActivation()
            } else {
                pendingMode = null
                awaitingUsageAccessGrant = false
                showToast("Sin notificaciones no se pudo completar la activación")
            }
        }
    }

    private fun ensureSelectedApp(): Boolean {
        if (viewModel.uiState.value.selectedApp != null) {
            return true
        }

        pendingMode = null
        awaitingUsageAccessGrant = false
        showToast("Primero elegí una app")
        return false
    }

    private fun startVpnControlService() {
        ContextCompat.startForegroundService(
            this,
            AppControlVpnService.createStartIntent(this)
        )
        viewModel.refreshPermissions()
    }

    private fun stopVpnControlService() {
        AppControlVpnService.requestStop(this)
        viewModel.refreshPermissions()
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}

