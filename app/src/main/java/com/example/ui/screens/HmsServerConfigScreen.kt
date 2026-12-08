package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.preferences.HmsConnectionConfig
import com.example.data.preferences.HmsDataMode
import com.example.data.remote.HmsUrlValidator
import com.example.data.repository.EndpointTestResult
import com.example.ui.components.EcosystemHeaderBanner
import com.example.ui.theme.ClinicalCritical
import com.example.ui.theme.ClinicalCriticalContainer
import com.example.ui.theme.ClinicalSuccess
import com.example.ui.theme.ClinicalSuccessContainer
import com.example.ui.viewmodel.HmsUiState

@Composable
fun HmsServerConfigScreen(
    uiState: HmsUiState,
    onSaveConfig: (HmsConnectionConfig) -> Unit,
    onTestEndpoint: (HmsConnectionConfig) -> Unit,
    onSyncLiveServer: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val saved = uiState.connectionConfig

    var dataMode by remember(saved) { mutableStateOf(saved.dataMode) }
    var hmsHost by remember(saved) { mutableStateOf(saved.hmsHost) }
    var hmsPort by remember(saved) { mutableStateOf(saved.hmsApiPort) }
    var ohifHost by remember(saved) { mutableStateOf(saved.ohifHost) }
    var ohifPort by remember(saved) { mutableStateOf(saved.ohifPort) }
    var ohifPath by remember(saved) { mutableStateOf(saved.ohifViewerPath) }
    var useHttps by remember(saved) { mutableStateOf(saved.useHttps) }
    var apiToken by remember(saved) { mutableStateOf(saved.apiToken) }
    var showToken by remember { mutableStateOf(false) }

    LaunchedEffect(saved) {
        dataMode = saved.dataMode
        hmsHost = saved.hmsHost
        hmsPort = saved.hmsApiPort
        ohifHost = saved.ohifHost
        ohifPort = saved.ohifPort
        ohifPath = saved.ohifViewerPath
        useHttps = saved.useHttps
        apiToken = saved.apiToken
    }

    val draftConfig = HmsConnectionConfig(
        dataMode = dataMode,
        hmsHost = hmsHost,
        hmsApiPort = hmsPort,
        ohifHost = ohifHost,
        ohifPort = ohifPort,
        ohifViewerPath = ohifPath,
        useHttps = useHttps,
        apiToken = apiToken,
        activePortal = saved.activePortal
    )

    val hostError = HmsUrlValidator.validateHostAndPort(hmsHost, hmsPort)
    val ohifError = HmsUrlValidator.validateHostAndPort(ohifHost, ohifPort)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            EcosystemHeaderBanner(
                title = "HMS Server & Security Link",
                subtitle = "Configure IP addresses, ports, TLS encryption, and OHIF endpoints",
                config = draftConfig,
                onServerClick = {},
                onToggleDarkTheme = onToggleDarkTheme
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (saved.isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Appearance Theme", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (saved.isDarkTheme) {
                                    "Dark Sky Mode enabled"
                                } else {
                                    "Calm Light Sky Mode enabled"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = saved.isDarkTheme,
                        onCheckedChange = onToggleDarkTheme,
                        modifier = Modifier.testTag("settings_theme_toggle_switch")
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text("Operating Mode", style = MaterialTheme.typography.titleMedium)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = dataMode == HmsDataMode.SANDBOX,
                            onClick = { dataMode = HmsDataMode.SANDBOX },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("mode_sandbox_button")
                        ) {
                            Text("Clinical Sandbox")
                        }
                        SegmentedButton(
                            selected = dataMode == HmsDataMode.LIVE_HMS,
                            onClick = { dataMode = HmsDataMode.LIVE_HMS },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("mode_live_button")
                        ) {
                            Text("Live HMS Server")
                        }
                    }
                    Text(
                        text = if (dataMode == HmsDataMode.SANDBOX) {
                            "Sandbox uses local encrypted device storage so Doctor, Patient, and DICOM flows run offline until your HMS backend is ready."
                        } else {
                            "Live Mode dispatches authenticated REST calls to your configured HMS IP and port."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text("HMS API Endpoint (IP / Host & Port)", style = MaterialTheme.typography.titleMedium)

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = hmsHost,
                            onValueChange = { hmsHost = it },
                            label = { Text("HMS Host or IP") },
                            placeholder = { Text("192.168.10.50") },
                            singleLine = true,
                            isError = hostError != null,
                            modifier = Modifier
                                .weight(2f)
                                .testTag("hms_host_input")
                        )
                        OutlinedTextField(
                            value = hmsPort,
                            onValueChange = { hmsPort = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Port") },
                            placeholder = { Text("8443") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = hostError != null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hms_port_input")
                        )
                    }
                    if (hostError != null) {
                        Text(
                            text = hostError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Text("OHIF Radiology Viewer Endpoint", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = ohifHost,
                            onValueChange = { ohifHost = it },
                            label = { Text("OHIF Host or IP") },
                            placeholder = { Text("192.168.10.51") },
                            singleLine = true,
                            isError = ohifError != null,
                            modifier = Modifier
                                .weight(2f)
                                .testTag("ohif_host_input")
                        )
                        OutlinedTextField(
                            value = ohifPort,
                            onValueChange = { ohifPort = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Port") },
                            placeholder = { Text("3000") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = ohifError != null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ohif_port_input")
                        )
                    }

                    OutlinedTextField(
                        value = ohifPath,
                        onValueChange = { ohifPath = it },
                        label = { Text("OHIF Viewer Path") },
                        placeholder = { Text("/viewer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Enforce HTTPS / TLS", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Recommended for encrypted PHI & DICOM transmission",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = useHttps,
                            onCheckedChange = { useHttps = it },
                            modifier = Modifier.testTag("https_toggle")
                        )
                    }

                    OutlinedTextField(
                        value = apiToken,
                        onValueChange = { apiToken = it },
                        label = { Text("HMS Bearer Auth Token (Optional)") },
                        placeholder = { Text("Paste clinical JWT / service token") },
                        singleLine = true,
                        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showToken = !showToken }) {
                                Icon(
                                    imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showToken) "Hide token" else "Show token"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hms_token_input")
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Text("Resolved Endpoints", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "API: ${draftConfig.buildHmsBaseUrl()}",
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                text = "OHIF: ${draftConfig.buildOhifStudyUrl("<StudyInstanceUID>")}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { onTestEndpoint(draftConfig) },
                            enabled = !uiState.isTestingEndpoint && hostError == null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_hms_connection_button")
                        ) {
                            if (uiState.isTestingEndpoint) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Link")
                        }
                        Button(
                            onClick = { onSaveConfig(draftConfig) },
                            enabled = hostError == null && ohifError == null,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_hms_config_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Config")
                        }
                    }

                    if (dataMode == HmsDataMode.LIVE_HMS) {
                        Button(
                            onClick = {
                                onSaveConfig(draftConfig)
                                onSyncLiveServer()
                            },
                            enabled = !uiState.isTestingEndpoint && hostError == null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sync_live_hms_button")
                        ) {
                            Icon(Icons.Rounded.CloudSync, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sync Records from Live HMS")
                        }
                    }

                    uiState.endpointTestResult?.let { result ->
                        val isOk = result is EndpointTestResult.Success
                        Surface(
                            color = if (isOk) ClinicalSuccessContainer else ClinicalCriticalContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isOk) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (isOk) ClinicalSuccess else ClinicalCritical
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when (result) {
                                        is EndpointTestResult.Success -> "${result.message} (${result.latencyMs} ms)"
                                        is EndpointTestResult.Failure -> result.message
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Api, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("HMS Backend Contract Reference", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "When your Hospital Management System server is ready, expose these REST routes over HTTPS with Bearer token auth:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(
                        "GET  /api/v1/health",
                        "GET  /api/v1/doctor/schedule",
                        "GET  /api/v1/patients",
                        "POST /api/v1/prescriptions/{id}/decision",
                        "GET  /api/v1/patient/appointments",
                        "POST /api/v1/patient/appointments",
                        "GET  /api/v1/patient/labs",
                        "GET  /api/v1/patient/invoices",
                        "POST /api/v1/patient/invoices/{id}/pay",
                        "GET  /api/v1/radiology/studies"
                    ).forEach { route ->
                        Text(text = route, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
