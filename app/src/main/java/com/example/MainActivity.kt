package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Person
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
import com.example.ui.screens.DoctorPortalScreen
import com.example.ui.screens.HmsServerConfigScreen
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

    LaunchedEffect(uiState.statusBannerMessage) {
        uiState.statusBannerMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val navItems = remember {
        listOf(
            PortalNavItem(
                portal = AppPortal.DOCTOR,
                label = "Doctor",
                selectedIcon = Icons.Rounded.MedicalServices,
                unselectedIcon = Icons.Outlined.MedicalServices,
                testTag = "nav_doctor"
            ),
            PortalNavItem(
                portal = AppPortal.PATIENT,
                label = "Patient",
                selectedIcon = Icons.Rounded.Person,
                unselectedIcon = Icons.Outlined.Person,
                testTag = "nav_patient"
            ),
            PortalNavItem(
                portal = AppPortal.RADIOLOGY,
                label = "Radiology",
                selectedIcon = Icons.Rounded.MonitorHeart,
                unselectedIcon = Icons.Outlined.MonitorHeart,
                testTag = "nav_radiology"
            ),
            PortalNavItem(
                portal = AppPortal.SERVER,
                label = "HMS Link",
                selectedIcon = Icons.Rounded.Hub,
                unselectedIcon = Icons.Outlined.Hub,
                testTag = "nav_server"
            )
        )
    }

    val activePortal = uiState.connectionConfig.activePortal

    if (activePortal != AppPortal.DOCTOR &&
        uiState.selectedPatientId == null &&
        uiState.selectedStudyId == null
    ) {
        BackHandler {
            viewModel.selectPortal(AppPortal.DOCTOR)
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
                        onOpenServerConfig = { viewModel.selectPortal(AppPortal.SERVER) },
                        onToggleDarkTheme = viewModel::toggleDarkTheme,
                        onSelectPatient = viewModel::openPatientDetail,
                        onUpdateScheduleStatus = viewModel::updateScheduleStatus,
                        onDecidePrescription = viewModel::decidePrescription,
                        onOpenPatientRadiology = viewModel::openStudyForPatient,
                        modifier = contentModifier
                    )

                    AppPortal.PATIENT -> PatientPortalScreen(
                        uiState = uiState,
                        onOpenServerConfig = { viewModel.selectPortal(AppPortal.SERVER) },
                        onToggleDarkTheme = viewModel::toggleDarkTheme,
                        onBookAppointment = viewModel::bookAppointment,
                        onCancelAppointment = viewModel::cancelAppointment,
                        onPayInvoice = viewModel::payInvoice,
                        modifier = contentModifier
                    )

                    AppPortal.RADIOLOGY -> RadiologyPortalScreen(
                        uiState = uiState,
                        onOpenServerConfig = { viewModel.selectPortal(AppPortal.SERVER) },
                        onToggleDarkTheme = viewModel::toggleDarkTheme,
                        onSelectStudy = viewModel::openRadiologyStudy,
                        modifier = contentModifier
                    )

                    AppPortal.SERVER -> HmsServerConfigScreen(
                        uiState = uiState,
                        onSaveConfig = viewModel::saveConnectionConfig,
                        onTestEndpoint = viewModel::testEndpoint,
                        onSyncLiveServer = viewModel::syncLiveServer,
                        onToggleDarkTheme = viewModel::toggleDarkTheme,
                        modifier = contentModifier
                    )
                }
            }
        }
    }
}
