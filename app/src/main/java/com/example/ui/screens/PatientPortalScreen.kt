package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import com.example.data.local.AppointmentEntity
import com.example.data.local.BillingInvoiceEntity
import com.example.data.local.LabResultEntity
import com.example.ui.components.ClinicalKpiCard
import com.example.ui.components.ClinicalStatusPill
import com.example.ui.components.EcosystemHeaderBanner
import com.example.ui.components.toneForStatus
import com.example.ui.localization.labelsFor
import com.example.ui.theme.ClinicalCritical
import com.example.ui.theme.ClinicalInfo
import com.example.ui.theme.ClinicalSuccess
import com.example.ui.theme.ClinicalWarning
import com.example.ui.viewmodel.HmsUiState
import java.util.Locale

@Composable
fun PatientPortalScreen(
    uiState: HmsUiState,
    onStatusBadgeClick: () -> Unit,
    onLogout: () -> Unit,
    onBookAppointment: (String, String, String, String, String, String, String) -> Unit,
    onCancelAppointment: (String) -> Unit,
    onPayInvoice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = labelsFor(uiState.connectionConfig.appLanguage)
    var activeTab by remember { mutableIntStateOf(0) }
    var showBookingDialog by remember { mutableStateOf(false) }

    val pendingDue = uiState.invoices
        .filter { it.status == "Pending" }
        .sumOf { it.patientDue }
    val abnormalLabCount = uiState.labResults.count { it.flag != "Normal" }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            EcosystemHeaderBanner(
                title = labels.patientPortalTitle,
                subtitle = "MRN-482910 • Primary Care Linked",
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
                    label = "Flagged Labs",
                    value = abnormalLabCount.toString(),
                    icon = Icons.Rounded.Biotech,
                    accentColor = if (abnormalLabCount > 0) ClinicalWarning else ClinicalSuccess,
                    modifier = Modifier.weight(1f)
                )
                ClinicalKpiCard(
                    label = "Balance Due",
                    value = String.format(Locale.US, "$%.2f", pendingDue),
                    icon = Icons.Rounded.ReceiptLong,
                    accentColor = if (pendingDue > 0.0) ClinicalInfo else ClinicalSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            val tabs = listOf("Appointments", "Lab Results", "Billing")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = activeTab == index,
                        onClick = { activeTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        modifier = Modifier.testTag("patient_tab_$index")
                    ) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        when (activeTab) {
            0 -> {
                item {
                    Button(
                        onClick = { showBookingDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("book_appointment_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Book New Appointment")
                    }
                }

                items(uiState.appointments, key = { it.id }) { appt ->
                    AppointmentCard(
                        appointment = appt,
                        onCancel = { onCancelAppointment(appt.id) }
                    )
                }
            }

            1 -> {
                items(uiState.labResults, key = { it.id }) { lab ->
                    LabResultCard(lab = lab)
                }
            }

            2 -> {
                items(uiState.invoices, key = { it.id }) { invoice ->
                    BillingInvoiceCard(
                        invoice = invoice,
                        onPayNow = { onPayInvoice(invoice.id) }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showBookingDialog) {
        BookAppointmentDialog(
            onDismiss = { showBookingDialog = false },
            onConfirm = { dept, doctor, date, time, visitType, reason ->
                onBookAppointment(
                    "Elena Vance",
                    dept,
                    doctor,
                    date,
                    time,
                    visitType,
                    reason
                )
                showBookingDialog = false
            }
        )
    }
}

@Composable
private fun AppointmentCard(
    appointment: AppointmentEntity,
    onCancel: () -> Unit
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (appointment.visitType == "Telehealth") {
                            Icons.Rounded.Videocam
                        } else {
                            Icons.Rounded.CalendarMonth
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${appointment.dateLabel} • ${appointment.timeSlot}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                ClinicalStatusPill(
                    label = appointment.status,
                    tone = toneForStatus(appointment.status)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = appointment.doctorName, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${appointment.department} • ${appointment.visitType}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = appointment.reason,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (appointment.status == "Confirmed") {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("cancel_appt_${appointment.id}")
                ) {
                    Text("Cancel Appointment")
                }
            }
        }
    }
}

@Composable
private fun LabResultCard(lab: LabResultEntity) {
    val span = (lab.maxRef - lab.minRef).coerceAtLeast(0.01)
    val clampedRatio = (((lab.measuredValue - lab.minRef) / span).toFloat()).coerceIn(0.05f, 0.95f)
    val indicatorColor = when (lab.flag) {
        "Normal" -> ClinicalSuccess
        "Critical" -> ClinicalCritical
        else -> ClinicalWarning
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lab.panelName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(text = lab.testName, style = MaterialTheme.typography.titleMedium)
                }
                ClinicalStatusPill(label = lab.flag, tone = toneForStatus(lab.flag))
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${lab.measuredValue} ${lab.unit}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = indicatorColor
                )
                Text(
                    text = "Ref: ${lab.referenceRange}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            // Reference Range Visual Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clampedRatio)
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(indicatorColor)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "${lab.clinicianComment} • Collected ${lab.collectedAt}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BillingInvoiceCard(
    invoice: BillingInvoiceEntity,
    onPayNow: () -> Unit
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
                    Text(
                        text = invoice.invoiceNumber,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(text = invoice.serviceSummary, style = MaterialTheme.typography.titleMedium)
                }
                ClinicalStatusPill(label = invoice.status, tone = toneForStatus(invoice.status))
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = invoice.itemizedDetails,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Gross Hospital Charges", style = MaterialTheme.typography.bodySmall)
                        Text(
                            String.format(Locale.US, "$%.2f", invoice.totalAmount),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Insurance Covered", style = MaterialTheme.typography.bodySmall)
                        Text(
                            String.format(Locale.US, "-$%.2f", invoice.insuranceCovered),
                            style = MaterialTheme.typography.labelMedium,
                            color = ClinicalSuccess
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Patient Responsibility",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            String.format(Locale.US, "$%.2f", invoice.patientDue),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Due ${invoice.dueDate}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (invoice.status == "Pending") {
                    Button(
                        onClick = onPayNow,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.testTag("pay_invoice_${invoice.id}")
                    ) {
                        Icon(Icons.Rounded.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pay Now")
                    }
                }
            }
        }
    }
}

@Composable
private fun BookAppointmentDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, String) -> Unit
) {
    val departments = listOf(
        "Pulmonology" to "Dr. S. Reynolds",
        "Cardiology" to "Dr. H. Takahashi",
        "Neurology" to "Dr. A. Patel",
        "Radiology Follow-up" to "Dr. N. Al-Mansoor"
    )
    val slots = listOf("09:30 AM", "11:00 AM", "02:30 PM", "04:00 PM")

    var selectedDeptIdx by remember { mutableIntStateOf(0) }
    var selectedSlotIdx by remember { mutableIntStateOf(0) }
    var visitType by remember { mutableStateOf("In-Person") }
    var dateLabel by remember { mutableStateOf("Dec 15, 2026") }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Book Appointment", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Department & Clinician", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    departments.forEachIndexed { idx, pair ->
                        FilterChip(
                            selected = selectedDeptIdx == idx,
                            onClick = { selectedDeptIdx = idx },
                            label = { Text(pair.first) }
                        )
                    }
                }
                Text(
                    text = "Assigned: ${departments[selectedDeptIdx].second}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )

                Text("Visit Mode", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("In-Person", "Telehealth").forEach { mode ->
                        FilterChip(
                            selected = visitType == mode,
                            onClick = { visitType = mode },
                            label = { Text(mode) }
                        )
                    }
                }

                OutlinedTextField(
                    value = dateLabel,
                    onValueChange = { dateLabel = it },
                    label = { Text("Preferred Date") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Available Slots", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    slots.forEachIndexed { idx, slot ->
                        FilterChip(
                            selected = selectedSlotIdx == idx,
                            onClick = { selectedSlotIdx = idx },
                            label = { Text(slot) }
                        )
                    }
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason for Visit") },
                    placeholder = { Text("Symptoms or follow-up details") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("appointment_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val (dept, doc) = departments[selectedDeptIdx]
                    onConfirm(dept, doc, dateLabel.ifBlank { "Dec 15, 2026" }, slots[selectedSlotIdx], visitType, reason)
                },
                modifier = Modifier.testTag("confirm_book_appointment")
            ) {
                Text("Confirm Booking")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
