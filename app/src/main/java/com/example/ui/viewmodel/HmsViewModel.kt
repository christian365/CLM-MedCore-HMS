package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppointmentEntity
import com.example.data.local.BillingInvoiceEntity
import com.example.data.local.DoctorScheduleEntity
import com.example.data.local.HmsDatabase
import com.example.data.local.LabResultEntity
import com.example.data.local.PatientRecordEntity
import com.example.data.local.PrescriptionEntity
import com.example.data.local.RadiologyStudyEntity
import com.example.data.preferences.AppPortal
import com.example.data.preferences.HmsConnectionConfig
import com.example.data.preferences.HmsConnectionPreferences
import com.example.data.repository.EndpointTestResult
import com.example.data.repository.HmsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HmsUiState(
    val isLoading: Boolean = true,
    val connectionConfig: HmsConnectionConfig = HmsConnectionConfig(),
    val patients: List<PatientRecordEntity> = emptyList(),
    val schedules: List<DoctorScheduleEntity> = emptyList(),
    val prescriptions: List<PrescriptionEntity> = emptyList(),
    val appointments: List<AppointmentEntity> = emptyList(),
    val labResults: List<LabResultEntity> = emptyList(),
    val invoices: List<BillingInvoiceEntity> = emptyList(),
    val radiologyStudies: List<RadiologyStudyEntity> = emptyList(),
    val selectedPatientId: String? = null,
    val selectedStudyId: String? = null,
    val statusBannerMessage: String? = null,
    val isTestingEndpoint: Boolean = false,
    val endpointTestResult: EndpointTestResult? = null
)

class HmsViewModel(application: Application) : AndroidViewModel(application) {
    private val database = HmsDatabase.getInstance(application)
    private val preferences = HmsConnectionPreferences(application)
    private val repository = HmsRepository(database.hmsDao(), preferences)

    private val _selectedPatientId = MutableStateFlow<String?>(null)
    private val _selectedStudyId = MutableStateFlow<String?>(null)
    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _isTesting = MutableStateFlow(false)
    private val _endpointTestResult = MutableStateFlow<EndpointTestResult?>(null)
    private val _isReady = MutableStateFlow(false)

    val selectedPatientId: StateFlow<String?> = _selectedPatientId.asStateFlow()
    val selectedStudyId: StateFlow<String?> = _selectedStudyId.asStateFlow()

    private val coreDataFlow = combine(
        repository.connectionConfig,
        repository.patientRecords,
        repository.doctorSchedules,
        repository.prescriptions,
        repository.appointments
    ) { config, patients, schedules, prescriptions, appointments ->
        CoreClinicalTuple(config, patients, schedules, prescriptions, appointments)
    }

    private val diagnosticsDataFlow = combine(
        repository.labResults,
        repository.billingInvoices,
        repository.radiologyStudies,
        _isReady
    ) { labs, invoices, studies, ready ->
        DiagnosticsTuple(labs, invoices, studies, ready)
    }

    private val interactionFlow = combine(
        _selectedPatientId,
        _selectedStudyId,
        _statusBanner,
        _isTesting,
        _endpointTestResult
    ) { patId, studyId, banner, testing, testResult ->
        InteractionTuple(patId, studyId, banner, testing, testResult)
    }

    val uiState: StateFlow<HmsUiState> = combine(
        coreDataFlow,
        diagnosticsDataFlow,
        interactionFlow
    ) { core, diag, inter ->
        HmsUiState(
            isLoading = !diag.ready,
            connectionConfig = core.config,
            patients = core.patients,
            schedules = core.schedules,
            prescriptions = core.prescriptions,
            appointments = core.appointments,
            labResults = diag.labs,
            invoices = diag.invoices,
            radiologyStudies = diag.studies,
            selectedPatientId = inter.selectedPatientId,
            selectedStudyId = inter.selectedStudyId,
            statusBannerMessage = inter.statusBanner,
            isTestingEndpoint = inter.isTesting,
            endpointTestResult = inter.testResult
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HmsUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            _isReady.value = true
        }
    }

    fun selectPortal(portal: AppPortal) {
        viewModelScope.launch {
            repository.setActivePortal(portal)
        }
    }

    fun toggleDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDarkTheme(enabled)
        }
    }

    fun openPatientDetail(patientId: String?) {
        _selectedPatientId.value = patientId
    }

    fun openRadiologyStudy(studyId: String?) {
        _selectedStudyId.value = studyId
    }

    fun openStudyForPatient(patientId: String) {
        val match = uiState.value.radiologyStudies.firstOrNull { it.patientId == patientId }
        if (match != null) {
            _selectedStudyId.value = match.id
            selectPortal(AppPortal.RADIOLOGY)
        } else {
            _statusBanner.value = "No radiology studies indexed for this patient yet."
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun updateScheduleStatus(scheduleId: String, newStatus: String) {
        viewModelScope.launch {
            repository.updateScheduleStatus(scheduleId, newStatus)
            _statusBanner.value = "Schedule updated to $newStatus"
        }
    }

    fun decidePrescription(prescriptionId: String, status: String, note: String) {
        viewModelScope.launch {
            repository.decidePrescription(prescriptionId, status, note)
                .onSuccess {
                    _statusBanner.value = "Prescription marked as $status"
                }
                .onFailure { err ->
                    _statusBanner.value = "Sync error: ${err.localizedMessage ?: "Failed to update prescription"}"
                }
        }
    }

    fun bookAppointment(
        patientName: String,
        department: String,
        doctorName: String,
        dateLabel: String,
        timeSlot: String,
        visitType: String,
        reason: String
    ) {
        viewModelScope.launch {
            repository.bookAppointment(
                patientName = patientName,
                department = department,
                doctorName = doctorName,
                dateLabel = dateLabel,
                timeSlot = timeSlot,
                visitType = visitType,
                reason = reason
            ).onSuccess {
                _statusBanner.value = "Appointment confirmed with $doctorName ($dateLabel at $timeSlot)"
            }.onFailure { err ->
                _statusBanner.value = "Booking failed: ${err.localizedMessage ?: "Unable to connect"}"
            }
        }
    }

    fun cancelAppointment(id: String) {
        viewModelScope.launch {
            repository.cancelAppointment(id)
            _statusBanner.value = "Appointment cancelled"
        }
    }

    fun payInvoice(invoiceId: String) {
        viewModelScope.launch {
            repository.payInvoice(invoiceId)
                .onSuccess {
                    _statusBanner.value = "Payment recorded & receipt issued"
                }
                .onFailure { err ->
                    _statusBanner.value = "Payment failed: ${err.localizedMessage ?: "Server error"}"
                }
        }
    }

    fun saveConnectionConfig(config: HmsConnectionConfig) {
        viewModelScope.launch {
            repository.saveConnectionConfig(config)
            _statusBanner.value = "HMS configuration saved (${config.dataMode.name.replace('_', ' ')})"
        }
    }

    fun testEndpoint(config: HmsConnectionConfig) {
        viewModelScope.launch {
            _isTesting.value = true
            _endpointTestResult.value = null
            repository.saveConnectionConfig(config)
            val result = repository.testHmsEndpoint(config)
            _endpointTestResult.value = result
            _isTesting.value = false
        }
    }

    fun syncLiveServer() {
        viewModelScope.launch {
            _isTesting.value = true
            repository.syncFromLiveServer()
                .onSuccess { msg -> _statusBanner.value = msg }
                .onFailure { err -> _statusBanner.value = "Sync failed: ${err.localizedMessage}" }
            _isTesting.value = false
        }
    }

    private data class CoreClinicalTuple(
        val config: HmsConnectionConfig,
        val patients: List<PatientRecordEntity>,
        val schedules: List<DoctorScheduleEntity>,
        val prescriptions: List<PrescriptionEntity>,
        val appointments: List<AppointmentEntity>
    )

    private data class DiagnosticsTuple(
        val labs: List<LabResultEntity>,
        val invoices: List<BillingInvoiceEntity>,
        val studies: List<RadiologyStudyEntity>,
        val ready: Boolean
    )

    private data class InteractionTuple(
        val selectedPatientId: String?,
        val selectedStudyId: String?,
        val statusBanner: String?,
        val isTesting: Boolean,
        val testResult: EndpointTestResult?
    )
}
