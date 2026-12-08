package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DoctorScheduleEntity
import com.example.data.local.PatientRecordEntity
import com.example.data.local.PrescriptionEntity
import com.example.ui.components.ClinicalKpiCard
import com.example.ui.components.ClinicalStatusPill
import com.example.ui.components.EcosystemHeaderBanner
import com.example.ui.components.VitalBadge
import com.example.ui.components.toneForStatus
import com.example.ui.localization.labelsFor
import com.example.ui.theme.ClinicalCritical
import com.example.ui.theme.ClinicalCriticalContainer
import com.example.ui.theme.ClinicalInfo
import com.example.ui.theme.ClinicalSuccess
import com.example.ui.theme.ClinicalWarning
import com.example.ui.viewmodel.HmsUiState

@Composable
fun DoctorPortalScreen(
    uiState: HmsUiState,
    onStatusBadgeClick: () -> Unit,
    onLogout: () -> Unit,
    onSelectPatient: (String?) -> Unit,
    onUpdateScheduleStatus: (String, String) -> Unit,
    onDecidePrescription: (String, String, String) -> Unit,
    onOpenPatientRadiology: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = labelsFor(uiState.connectionConfig.appLanguage)
    val selectedPatient = uiState.patients.firstOrNull { it.id == uiState.selectedPatientId }

    if (selectedPatient != null) {
        BackHandler { onSelectPatient(null) }
        PatientEhrDetailView(
            patient = selectedPatient,
            prescriptions = uiState.prescriptions.filter { it.patientId == selectedPatient.id },
            onBack = { onSelectPatient(null) },
            onOpenRadiology = { onOpenPatientRadiology(selectedPatient.id) },
            modifier = modifier
        )
        return
    }

    var activeTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var pendingRxForDialog by remember { mutableStateOf<PrescriptionEntity?>(null) }
    var dialogTargetStatus by remember { mutableStateOf("Approved") }
    var doctorNoteInput by remember { mutableStateOf("") }

    val pendingRxCount = uiState.prescriptions.count { it.status == "Pending" }
    val activeConsultsCount = uiState.schedules.count { it.status != "Completed" }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            EcosystemHeaderBanner(
                title = labels.doctorPortalTitle,
                subtitle = "Internal Medicine & Critical Care",
                config = uiState.connectionConfig,
                currentUser = uiState.currentUser,
                onStatusBadgeClick = onStatusBadgeClick,
                onLogout = onLogout
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ClinicalKpiCard(
                    label = "Active Rounds",
                    value = activeConsultsCount.toString(),
                    icon = Icons.Rounded.CalendarToday,
                    accentColor = ClinicalInfo,
                    modifier = Modifier.weight(1f)
                )
                ClinicalKpiCard(
                    label = "Pending Rx",
                    value = pendingRxCount.toString(),
                    icon = Icons.Rounded.Medication,
                    accentColor = if (pendingRxCount > 0) ClinicalWarning else ClinicalSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            val tabs = listOf(
                "Schedule",
                "Patients",
                if (pendingRxCount > 0) "Rx ($pendingRxCount)" else "Rx Queue"
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = activeTab == index,
                        onClick = { activeTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        modifier = Modifier.testTag("doctor_tab_$index")
                    ) {
                        Text(
                            text = label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        when (activeTab) {
            0 -> {
                items(uiState.schedules, key = { it.id }) { slot ->
                    ScheduleSlotCard(
                        slot = slot,
                        onOpenPatient = { onSelectPatient(slot.patientId) },
                        onCycleStatus = { nextStatus ->
                            onUpdateScheduleStatus(slot.id, nextStatus)
                        }
                    )
                }
            }

            1 -> {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search patient name, MRN, or ward...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("doctor_patient_search")
                    )
                }

                val filteredPatients = uiState.patients.filter {
                    val q = searchQuery.trim().lowercase()
                    q.isEmpty() ||
                        it.fullName.lowercase().contains(q) ||
                        it.mrn.lowercase().contains(q) ||
                        it.wardOrRoom.lowercase().contains(q)
                }

                if (filteredPatients.isEmpty()) {
                    item {
                        EmptyClinicalState(
                            icon = Icons.Rounded.PersonSearch,
                            title = "No matching patient records",
                            subtitle = "Try searching by full name, MRN code, or ward."
                        )
                    }
                } else {
                    items(filteredPatients, key = { it.id }) { patient ->
                        PatientSummaryCard(
                            patient = patient,
                            onClick = { onSelectPatient(patient.id) }
                        )
                    }
                }
            }

            2 -> {
                items(uiState.prescriptions, key = { it.id }) { rx ->
                    PrescriptionApprovalCard(
                        rx = rx,
                        onApproveClick = {
                            pendingRxForDialog = rx
                            dialogTargetStatus = "Approved"
                            doctorNoteInput = ""
                        },
                        onHoldClick = {
                            pendingRxForDialog = rx
                            dialogTargetStatus = "Held"
                            doctorNoteInput = ""
                        }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    pendingRxForDialog?.let { rx ->
        AlertDialog(
            onDismissRequest = { pendingRxForDialog = null },
            title = {
                Text(
                    text = if (dialogTargetStatus == "Approved") "Approve Prescription" else "Hold Prescription",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${rx.medicationName} (${rx.dosage}) for ${rx.patientName} (${rx.mrn})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    OutlinedTextField(
                        value = doctorNoteInput,
                        onValueChange = { doctorNoteInput = it },
                        label = { Text("Clinical verification note (optional)") },
                        placeholder = { Text("e.g., Renal dosing verified, proceed") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDecidePrescription(
                            rx.id,
                            dialogTargetStatus,
                            doctorNoteInput.ifBlank {
                                if (dialogTargetStatus == "Approved") "Clinically verified & signed" else "Held for review"
                            }
                        )
                        pendingRxForDialog = null
                    },
                    modifier = Modifier.testTag("confirm_rx_decision")
                ) {
                    Text(if (dialogTargetStatus == "Approved") "Sign & Approve" else "Confirm Hold")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRxForDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ScheduleSlotCard(
    slot: DoctorScheduleEntity,
    onOpenPatient: () -> Unit,
    onCycleStatus: (String) -> Unit
) {
    val nextStatus = when (slot.status) {
        "Waiting" -> "In Progress"
        "In Progress" -> "Completed"
        else -> "Waiting"
    }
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = slot.timeSlot,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = slot.visitType,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                ClinicalStatusPill(
                    label = slot.status,
                    tone = toneForStatus(slot.status)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = slot.patientName,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "${slot.mrn} • ${slot.department}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = slot.chiefComplaint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onOpenPatient,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_ehr_${slot.patientId}")
                ) {
                    Text("View EHR")
                }
                Button(
                    onClick = { onCycleStatus(nextStatus) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("advance_schedule_${slot.id}")
                ) {
                    Text(
                        text = when (slot.status) {
                            "Waiting" -> "Start Visit"
                            "In Progress" -> "Complete"
                            else -> "Reopen"
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PatientSummaryCard(
    patient: PatientRecordEntity,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("patient_card_${patient.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Text(
                            text = patient.fullName.split(" ").take(2).joinToString("") { it.take(1) },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(text = patient.fullName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${patient.mrn} • ${patient.age}y ${patient.gender} • ${patient.bloodType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                ClinicalStatusPill(
                    label = patient.wardOrRoom,
                    tone = toneForStatus("In Progress")
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = patient.primaryDiagnosis,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                VitalBadge("BP", patient.bloodPressure, Modifier.weight(1f))
                VitalBadge("HR", "${patient.heartRate} bpm", Modifier.weight(1f))
                VitalBadge("SpO2", "${patient.spo2}%", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PatientEhrDetailView(
    patient: PatientRecordEntity,
    prescriptions: List<PrescriptionEntity>,
    onBack: () -> Unit,
    onOpenRadiology: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("ehr_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Doctor Portal"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = patient.fullName, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "${patient.mrn} • ${patient.wardOrRoom}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ClinicalStatusPill(label = patient.bloodType, tone = toneForStatus("Confirmed"))
            }
        }

        item {
            Surface(
                color = if (patient.allergies.contains("None", ignoreCase = true)) {
                    MaterialTheme.colorScheme.surfaceVariant
                } else {
                    ClinicalCriticalContainer
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = if (patient.allergies.contains("None", ignoreCase = true)) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            ClinicalCritical
                        }
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Allergies & Alerts",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = patient.allergies,
                            style = MaterialTheme.typography.bodyMedium
                        )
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
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = ClinicalCritical)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Latest Clinical Vitals", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        VitalBadge("BP (mmHg)", patient.bloodPressure, Modifier.weight(1f))
                        VitalBadge("Pulse", "${patient.heartRate} bpm", Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        VitalBadge("SpO2", "${patient.spo2}%", Modifier.weight(1f))
                        VitalBadge("Temp", "${patient.temperatureC} °C", Modifier.weight(1f))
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
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.MedicalServices,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clinical Assessment & Notes", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = patient.primaryDiagnosis,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = patient.clinicalNotes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onOpenRadiology,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ehr_open_pacs_button")
                    ) {
                        Icon(Icons.Rounded.LocalHospital, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open PACS / OHIF Radiology Study")
                    }
                }
            }
        }

        if (prescriptions.isNotEmpty()) {
            item {
                Text("Active & Pending Prescriptions", style = MaterialTheme.typography.titleMedium)
            }
            items(prescriptions, key = { it.id }) { rx ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rx.medicationName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${rx.dosage} • ${rx.frequency} (${rx.duration})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        ClinicalStatusPill(label = rx.status, tone = toneForStatus(rx.status))
                    }
                }
            }
        }
    }
}

@Composable
private fun PrescriptionApprovalCard(
    rx: PrescriptionEntity,
    onApproveClick: () -> Unit,
    onHoldClick: () -> Unit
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
                    Text(text = rx.medicationName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${rx.patientName} • ${rx.mrn}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ClinicalStatusPill(label = rx.status, tone = toneForStatus(rx.status))
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Regimen: ${rx.dosage} • ${rx.frequency} • ${rx.duration}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Ordered by ${rx.prescribedBy} (${rx.createdAt})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            rx.allergyWarning?.let { warning ->
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = ClinicalWarning,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = warning,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (rx.doctorNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Sign-off note: ${rx.doctorNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (rx.status == "Pending") {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onHoldClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rx_hold_${rx.id}")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hold")
                    }
                    Button(
                        onClick = onApproveClick,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rx_approve_${rx.id}")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Approve")
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyClinicalState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(28.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
