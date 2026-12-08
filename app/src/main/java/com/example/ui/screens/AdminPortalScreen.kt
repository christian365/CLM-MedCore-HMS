package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.UserAccountEntity
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.HmsConnectionConfig
import com.example.data.preferences.HmsDataMode
import com.example.data.remote.HmsUrlValidator
import com.example.data.repository.EndpointTestResult
import com.example.data.repository.UserRole
import com.example.ui.components.ClinicalStatusPill
import com.example.ui.components.EcosystemHeaderBanner
import com.example.ui.components.toneForStatus
import com.example.ui.localization.labelsFor
import com.example.ui.theme.ClinicalCritical
import com.example.ui.theme.ClinicalCriticalContainer
import com.example.ui.theme.ClinicalSuccess
import com.example.ui.theme.ClinicalSuccessContainer
import com.example.ui.theme.ClinicalWarning
import com.example.ui.theme.ClinicalWarningContainer
import com.example.ui.viewmodel.HmsUiState

@Composable
fun AdminPortalScreen(
    uiState: HmsUiState,
    onLogout: () -> Unit,
    onUnlockHms: (String) -> Unit,
    onLockHms: () -> Unit,
    onSaveConfig: (HmsConnectionConfig) -> Unit,
    onTestEndpoint: (HmsConnectionConfig) -> Unit,
    onSyncLiveServer: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onAdminRegisterUser: (String, String, String, UserRole, String, String) -> Unit,
    onSetUserActive: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val saved = uiState.connectionConfig
    val labels = labelsFor(saved.appLanguage)
    var activeTab by remember { mutableIntStateOf(0) } // 0=HMS Link, 1=Settings, 2=Users, 3=About
    var showUnlockDialog by remember { mutableStateOf(false) }
    var showCreateUserDialog by remember { mutableStateOf(false) }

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
        activePortal = saved.activePortal,
        isDarkTheme = saved.isDarkTheme,
        isHmsSettingsLocked = saved.isHmsSettingsLocked,
        appLanguage = saved.appLanguage,
        loggedInUserId = saved.loggedInUserId
    )

    val isLocked = saved.isHmsSettingsLocked
    val hostError = HmsUrlValidator.validateHostAndPort(hmsHost, hmsPort)
    val ohifError = HmsUrlValidator.validateHostAndPort(ohifHost, ohifPort)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            EcosystemHeaderBanner(
                title = labels.adminPortalTitle,
                subtitle = "Super-User Control • HMS Link, Themes, Language, Users & About",
                config = draftConfig,
                currentUser = uiState.currentUser,
                onStatusBadgeClick = { activeTab = 0 },
                onLogout = onLogout
            )
        }

        item {
            val tabs = listOf("HMS Link", "Settings", "Users", "About")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        modifier = Modifier.testTag("admin_tab_$idx")
                    ) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        when (activeTab) {
            0 -> {
                item {
                    Surface(
                        color = if (isLocked) ClinicalWarningContainer else ClinicalSuccessContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    tint = if (isLocked) ClinicalWarning else ClinicalSuccess
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (isLocked) "HMS Link Settings Locked" else "HMS Link Unlocked (Admin)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isLocked) ClinicalWarning else ClinicalSuccess
                                    )
                                    Text(
                                        text = if (isLocked) {
                                            "Verify your Super-User password to edit server IP, ports, or tokens."
                                        } else {
                                            "Remember to re-lock HMS settings after saving."
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (isLocked) {
                                Button(
                                    onClick = { showUnlockDialog = true },
                                    modifier = Modifier.testTag("unlock_hms_button")
                                ) {
                                    Text("Unlock")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onLockHms,
                                    modifier = Modifier.testTag("lock_hms_button")
                                ) {
                                    Text("Lock")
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
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text("Operating Mode", style = MaterialTheme.typography.titleMedium)
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = dataMode == HmsDataMode.SANDBOX,
                                    onClick = { if (!isLocked) dataMode = HmsDataMode.SANDBOX },
                                    enabled = !isLocked,
                                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                    modifier = Modifier.testTag("mode_sandbox_button")
                                ) {
                                    Text("Clinical Sandbox")
                                }
                                SegmentedButton(
                                    selected = dataMode == HmsDataMode.LIVE_HMS,
                                    onClick = { if (!isLocked) dataMode = HmsDataMode.LIVE_HMS },
                                    enabled = !isLocked,
                                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                    modifier = Modifier.testTag("mode_live_button")
                                ) {
                                    Text("Live HMS Server")
                                }
                            }

                            Text("HMS API Endpoint (IP / Host & Port)", style = MaterialTheme.typography.titleMedium)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = hmsHost,
                                    onValueChange = { hmsHost = it },
                                    enabled = !isLocked,
                                    label = { Text("HMS Host or IP") },
                                    singleLine = true,
                                    isError = hostError != null,
                                    modifier = Modifier
                                        .weight(2f)
                                        .testTag("hms_host_input")
                                )
                                OutlinedTextField(
                                    value = hmsPort,
                                    onValueChange = { hmsPort = it.filter { ch -> ch.isDigit() } },
                                    enabled = !isLocked,
                                    label = { Text("Port") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    isError = hostError != null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("hms_port_input")
                                )
                            }
                            if (hostError != null) {
                                Text(hostError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }

                            Text("OHIF Radiology Viewer Endpoint", style = MaterialTheme.typography.titleMedium)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = ohifHost,
                                    onValueChange = { ohifHost = it },
                                    enabled = !isLocked,
                                    label = { Text("OHIF Host or IP") },
                                    singleLine = true,
                                    isError = ohifError != null,
                                    modifier = Modifier
                                        .weight(2f)
                                        .testTag("ohif_host_input")
                                )
                                OutlinedTextField(
                                    value = ohifPort,
                                    onValueChange = { ohifPort = it.filter { ch -> ch.isDigit() } },
                                    enabled = !isLocked,
                                    label = { Text("Port") },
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
                                enabled = !isLocked,
                                label = { Text("OHIF Viewer Path") },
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
                                            "Encrypted PHI & DICOM transmission",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = useHttps,
                                    onCheckedChange = { useHttps = it },
                                    enabled = !isLocked,
                                    modifier = Modifier.testTag("https_toggle")
                                )
                            }

                            OutlinedTextField(
                                value = apiToken,
                                onValueChange = { apiToken = it },
                                enabled = !isLocked,
                                label = { Text("HMS Bearer Auth Token (Optional)") },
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
                                    Text("API: ${draftConfig.buildHmsBaseUrl()}", style = MaterialTheme.typography.labelSmall)
                                    Text("OHIF: ${draftConfig.buildOhifStudyUrl("<StudyInstanceUID>")}", style = MaterialTheme.typography.labelSmall)
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { onTestEndpoint(draftConfig) },
                                    enabled = !isLocked && !uiState.isTestingEndpoint && hostError == null,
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
                                    enabled = !isLocked && hostError == null && ohifError == null,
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
                                    enabled = !isLocked && !uiState.isTestingEndpoint && hostError == null,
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
            }

            1 -> {
                // App Settings (Themes & Language ONLY in Admin Portal)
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
                                    Text("Sky-Blue Appearance Theme", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (saved.isDarkTheme) "Dark Sky Mode active" else "Calm Light Sky Mode active",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = saved.isDarkTheme,
                                onCheckedChange = onToggleDarkTheme,
                                modifier = Modifier.testTag("admin_theme_toggle_switch")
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
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Application Language", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = "Select the clinical portal display language for CLM MedCore HMS.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                AppLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = saved.appLanguage == lang,
                                        onClick = { onSelectLanguage(lang) },
                                        label = { Text(lang.displayName) },
                                        modifier = Modifier.testTag("admin_lang_${lang.code}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Registered Users & Super-User Provisioning
                item {
                    Button(
                        onClick = { showCreateUserDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_add_user_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Register Staff / User Account")
                    }
                }

                items(uiState.users, key = { it.id }) { user ->
                    UserDirectoryCard(
                        user = user,
                        isSelf = user.id == uiState.currentUser?.id,
                        onToggleActive = { onSetUserActive(user.id, !user.isActive) }
                    )
                }
            }

            3 -> {
                // About & API Contract Reference
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("About CLM MedCore HMS", style = MaterialTheme.typography.titleMedium)
                            }
                            AboutRow("Application", "CLM MedCore HMS")
                            AboutRow("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                            AboutRow("Application ID", BuildConfig.APPLICATION_ID)
                            AboutRow("Imaging Engine", "Native Multi-Slice DICOM + OHIF WebView")
                            AboutRow("Security", "PBKDF2 Salted Auth • Locked HMS Link • TLS")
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
                                Text("HMS Backend API Contract", style = MaterialTheme.typography.titleMedium)
                            }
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
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showUnlockDialog) {
        UnlockHmsDialog(
            onDismiss = { showUnlockDialog = false },
            onConfirm = { password ->
                onUnlockHms(password)
                showUnlockDialog = false
            }
        )
    }

    if (showCreateUserDialog) {
        AdminCreateUserDialog(
            onDismiss = { showCreateUserDialog = false },
            onCreate = { name, username, email, role, dept, pass ->
                onAdminRegisterUser(name, username, email, role, dept, pass)
                showCreateUserDialog = false
            }
        )
    }
}

@Composable
private fun UserDirectoryCard(
    user: UserAccountEntity,
    isSelf: Boolean,
    onToggleActive: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = user.fullName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "@${user.username} • ${user.email}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ClinicalStatusPill(label = user.role, tone = toneForStatus(user.role))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${user.departmentOrMrn} • Added ${user.createdAt}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (!isSelf) {
                    OutlinedButton(onClick = onToggleActive) {
                        Text(if (user.isActive) "Suspend" else "Activate")
                    }
                } else {
                    ClinicalStatusPill(label = "Super User", tone = toneForStatus("Active"))
                }
            }
        }
    }
}

@Composable
private fun UnlockHmsDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Shield, contentDescription = null) },
        title = { Text("Unlock HMS Link Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter your Super-User Administrator password to unlock IP, port, TLS, and token settings.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Administrator Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unlock_hms_password_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(password) },
                modifier = Modifier.testTag("confirm_unlock_hms_button")
            ) {
                Text("Unlock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AdminCreateUserDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, UserRole, String, String) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var dept by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(UserRole.DOCTOR) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register HMS User") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    UserRole.entries.forEach { r ->
                        FilterChip(
                            selected = role == r,
                            onClick = { role = r },
                            label = { Text(r.name) }
                        )
                    }
                }
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true)
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                OutlinedTextField(value = dept, onValueChange = { dept = it }, label = { Text("Department / MRN") }, singleLine = true)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password (min 6 chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(fullName, username, email, role, dept, password) }) {
                Text("Create User")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AboutRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(120.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
