package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.preferences.AppPortal
import com.example.data.repository.UserRole
import com.example.ui.localization.labelsFor
import com.example.ui.screens.AdminPortalScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DoctorPortalScreen
import com.example.ui.screens.PatientPortalScreen
import com.example.ui.screens.RadiologyPortalScreen
import com.example.ui.theme.MedCoreHmsTheme
import com.example.ui.viewmodel.HmsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: HmsViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            MedCoreHmsTheme(darkTheme = uiState.connectionConfig.isDarkTheme) {
                MedCoreHmsApp(viewModel = viewModel)
            }
        }
    }
}

private data class PortalNavItem(
    val portal: AppPortal,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun MedCoreHmsApp(
    viewModel: HmsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val labels = labelsFor(uiState.connectionConfig.appLanguage)

    LaunchedEffect(uiState.statusBannerMessage) {
        uiState.statusBannerMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val currentUser = uiState.currentUser

    if (uiState.isLoading) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            CircularProgressIndicator()
        }
        return
    }

    if (currentUser == null) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            AuthScreen(
                uiState = uiState,
                onLogin = viewModel::login,
                onRegister = { fullName, username, email, role, dept, pass ->
                    viewModel.registerUser(
                        fullName = fullName,
                        username = username,
                        email = email,
                        role = role,
                        departmentOrMrn = dept,
                        password = pass,
                        requestedByAdmin = false,
                        autoSignIn = true
                    )
                },
                onClearError = viewModel::clearAuthError,
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    val isAdmin = currentUser?.role == UserRole.ADMIN.name
    val isPatientOnly = currentUser?.role == UserRole.PATIENT.name

    val navItems = remember(isAdmin, isPatientOnly, labels) {
        buildList {
            if (!isPatientOnly) {
                add(
                    PortalNavItem(
                        portal = AppPortal.DOCTOR,
                        label = labels.navDoctor,
                        selectedIcon = Icons.Rounded.MedicalServices,
                        unselectedIcon = Icons.Outlined.MedicalServices,
                        testTag = "nav_doctor"
                    )
                )
            }
            add(
                PortalNavItem(
                    portal = AppPortal.PATIENT,
                    label = labels.navPatient,
                    selectedIcon = Icons.Rounded.Person,
                    unselectedIcon = Icons.Outlined.Person,
                    testTag = "nav_patient"
                )
            )
            add(
                PortalNavItem(
                    portal = AppPortal.RADIOLOGY,
                    label = labels.navRadiology,
                    selectedIcon = Icons.Rounded.MonitorHeart,
                    unselectedIcon = Icons.Outlined.MonitorHeart,
                    testTag = "nav_radiology"
                )
            )
            if (isAdmin) {
                add(
                    PortalNavItem(
                        portal = AppPortal.ADMIN,
                        label = labels.navAdmin,
                        selectedIcon = Icons.Rounded.AdminPanelSettings,
                        unselectedIcon = Icons.Outlined.AdminPanelSettings,
                        testTag = "nav_admin"
                    )
                )
            }
        }
    }

    val rawPortal = uiState.connectionConfig.activePortal
    val activePortal = when {
        rawPortal == AppPortal.ADMIN && !isAdmin -> if (isPatientOnly) AppPortal.PATIENT else AppPortal.DOCTOR
        rawPortal == AppPortal.DOCTOR && isPatientOnly -> AppPortal.PATIENT
        else -> rawPortal
    }

    val homePortal = navItems.firstOrNull()?.portal ?: AppPortal.PATIENT
    if (activePortal != homePortal &&
        uiState.selectedPatientId == null &&
        uiState.selectedStudyId == null
    ) {
        BackHandler {
            viewModel.selectPortal(homePortal)
        }
    }

    val onStatusBadgeClick: () -> Unit = {
        if (isAdmin) {
            viewModel.selectPortal(AppPortal.ADMIN)
        } else {
            viewModel.notifyHmsLocked()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = activePortal == item.portal
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectPortal(item.portal) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navItems.forEach { item ->
                            val selected = activePortal == item.portal
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectPortal(item.portal) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                val contentModifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
                    .align(Alignment.Top)

                when (activePortal) {
                    AppPortal.DOCTOR -> DoctorPortalScreen(
                        uiState = uiState,
                        onStatusBadgeClick = onStatusBadgeClick,
                        onLogout = viewModel::logout,
                        onSelectPatient = viewModel::openPatientDetail,
                        onUpdateScheduleStatus = viewModel::updateScheduleStatus,
                        onDecidePrescription = viewModel::decidePrescription,
                        onOpenPatientRadiology = viewModel::openStudyForPatient,
                        modifier = contentModifier
                    )

                    AppPortal.PATIENT -> PatientPortalScreen(
                        uiState = uiState,
                        onStatusBadgeClick = onStatusBadgeClick,
                        onLogout = viewModel::logout,
                        onBookAppointment = viewModel::bookAppointment,
                        onCancelAppointment = viewModel::cancelAppointment,
                        onPayInvoice = viewModel::payInvoice,
                        modifier = contentModifier
                    )

                    AppPortal.RADIOLOGY -> RadiologyPortalScreen(
                        uiState = uiState,
                        onStatusBadgeClick = onStatusBadgeClick,
                        onLogout = viewModel::logout,
                        onSelectStudy = viewModel::openRadiologyStudy,
                        modifier = contentModifier
                    )

                    AppPortal.ADMIN -> AdminPortalScreen(
                        uiState = uiState,
                        onLogout = viewModel::logout,
                        onUnlockHms = viewModel::unlockHmsSettings,
                        onLockHms = viewModel::lockHmsSettings,
                        onSaveConfig = viewModel::saveConnectionConfig,
                        onTestEndpoint = viewModel::testEndpoint,
                        onSyncLiveServer = viewModel::syncLiveServer,
                        onToggleDarkTheme = viewModel::toggleDarkTheme,
                        onSelectLanguage = viewModel::setAppLanguage,
                        onAdminRegisterUser = { fullName, username, email, role, dept, pass ->
                            viewModel.registerUser(
                                fullName = fullName,
                                username = username,
                                email = email,
                                role = role,
                                departmentOrMrn = dept,
                                password = pass,
                                requestedByAdmin = true,
                                autoSignIn = false
                            )
                        },
                        onSetUserActive = viewModel::setUserActive,
                        modifier = contentModifier
                    )
                }
            }
        }
    }
}
