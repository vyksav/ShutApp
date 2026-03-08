package com.example.appsleep.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.appsleep.R
import com.example.appsleep.data.model.AppInfo
import com.example.appsleep.ui.components.AppPickerDialog
import com.example.appsleep.viewmodel.MainUiState

@Composable
fun MainScreen(
    uiState: MainUiState,
    onPickAppRequested: () -> Unit,
    onDismissPicker: () -> Unit,
    isPickerVisible: Boolean,
    onAppSelected: (AppInfo) -> Unit,
    onMasterToggle: (Boolean) -> Unit,
    onPartialToggle: (Boolean) -> Unit,
    onCompleteToggle: (Boolean) -> Unit,
    onClearError: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    val partialEnabled = uiState.manualInternetEnabled && uiState.autoBlockWhenInactive

    val completeEnabled = !uiState.manualInternetEnabled

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onClearError()
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
        ) {
            val scrollState = rememberScrollState()
            val minContentHeight = this@BoxWithConstraints.maxHeight

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minContentHeight)
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    HeaderSection(
                        isEnabled = uiState.runtimeState.isServiceRunning,
                        onEnabledChange = onMasterToggle
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    AppSelectionSection(
                        uiState = uiState,
                        onPickAppRequested = onPickAppRequested
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    ModeSection(
                        title = "Desconexión Parcial",
                        description = "Corta Internet apenas la app sale de primer plano y lo restablece al volver a abrirla",
                        checked = partialEnabled,
                        enabled = uiState.selectedApp != null,
                        onCheckedChange = onPartialToggle
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    ModeSection(
                        title = "Desconexión Completa",
                        description = "Corta Internet siempre, incluso cuando la app está abierta y en primer plano",
                        checked = completeEnabled,
                        enabled = uiState.selectedApp != null,
                        onCheckedChange = onCompleteToggle
                    )
                }
            }
        }
    }

    if (isPickerVisible) {
        AppPickerDialog(
            apps = uiState.installedApps,
            onDismiss = onDismissPicker,
            onAppSelected = onAppSelected
        )
    }
}

@Composable
private fun HeaderSection(
    isEnabled: Boolean,
    onEnabledChange: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.shutapp_logo),
                contentDescription = "Logo ShutApp",
                modifier = Modifier.size(92.dp),
                contentScale = ContentScale.Fit
            )
        }
        Text(
            text = "ShutApp",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Switch(
            checked = isEnabled,
            onCheckedChange = onEnabledChange
        )
    }
}

@Composable
private fun AppSelectionSection(
    uiState: MainUiState,
    onPickAppRequested: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                shape = MaterialTheme.shapes.large
            ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Aplicación objetivo",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Text(
                text = uiState.selectedApp?.appName ?: "Ninguna aplicación seleccionada",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Text(
                text = uiState.selectedApp?.packageName ?: "Elegí la app que querés controlar",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Button(onClick = onPickAppRequested) {
                Text(text = if (uiState.selectedApp == null) "Elegir app" else "Cambiar app")
            }
            if (uiState.isLoadingApps) {
                CircularProgressIndicator()
            }
        }
    }
}

@Composable
private fun ModeSection(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                shape = MaterialTheme.shapes.large
            ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled
            )
        }
    }
}

