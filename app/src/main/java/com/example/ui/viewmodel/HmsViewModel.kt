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
import com.example.data.local.UserAccountEntity
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.AppPortal
import com.example.data.preferences.HmsConnectionConfig
import com.example.data.preferences.HmsConnectionPreferences
import com.example.data.repository.EndpointTestResult
import com.example.data.repository.HmsRepository
import com.example.data.repository.UserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HmsUiState(
    val isLoading: Boolean = true,
    val connectionConfig: HmsConnectionConfig = HmsConnectionConfig(),
    val users: List<UserAccountEntity> = emptyList(),
    val currentUser: UserAccountEntity? = null,
    val hasAdminAccount: Boolean = false,
    val authError: String? = null,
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
    private val _authError = MutableStateFlow<String?>(null)
    private val _isTesting = MutableStateFlow(false)
    private val _endpointTestResult = MutableStateFlow<EndpointTestResult?>(null)
    private val _isReady = MutableStateFlow(false)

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
        repository.userAccounts,
        _isReady
    ) { labs, invoices, studies, users, ready ->
        DiagnosticsTuple(labs, invoices, studies, users, ready)
    }

    private val interactionFlow = combine(
        _selectedPatientId,
        _selectedStudyId,
        _statusBanner,
        _authError,
        _isTesting,
        _endpointTestResult
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        InteractionTuple(
            selectedPatientId = arr[0] as String?,
            selectedStudyId = arr[1] as String?,
            statusBanner = arr[2] as String?,
            authError = arr[3] as String?,
            isTesting = arr[4] as Boolean,
            testResult = arr[5] as EndpointTestResult?
        )
    }

    val uiState: StateFlow<HmsUiState> = combine(
        coreDataFlow,
        diagnosticsDataFlow,
        interactionFlow
    ) { core, diag, inter ->
        val activeUser = core.config.loggedInUserId?.let { uid ->
            diag.users.firstOrNull { it.id == uid && it.isActive }
        }
        val hasAdmin = diag.users.any { it.role == UserRole.ADMIN.name }
        HmsUiState(
            isLoading = !diag.ready,
            connectionConfig = core.config,
            users = diag.users,
            currentUser = activeUser,
            hasAdminAccount = hasAdmin,
            authError = inter.authError,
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

    fun clearAuthError() {
        _authError.value = null
    }

    fun registerUser(
        fullName: String,
        username: String,
        email: String,
        role: UserRole,
        departmentOrMrn: String,
        password: String,
        requestedByAdmin: Boolean = false,
        autoSignIn: Boolean = true
    ) {
        viewModelScope.launch {
            _authError.value = null
            repository.registerUser(
                fullName = fullName,
                username = username,
                email = email,
                role = role,
                departmentOrMrn = departmentOrMrn,
                password = password,
                requestedByAdmin = requestedByAdmin,
                autoSignIn = autoSignIn
            ).onSuccess { created ->
                _statusBanner.value = if (autoSignIn) {
                    "Welcome, ${created.fullName} (${created.role})"
                } else {
                    "Registered ${created.fullName} as ${created.role}"
                }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Registration failed"
                _authError.value = msg
                _statusBanner.value = msg
            }
        }
    }

    fun login(identifier: String, password: String) {
        viewModelScope.launch {
            _authError.value = null
            repository.login(identifier, password)
                .onSuccess { user ->
                    _selectedPatientId.value = null
                    _selectedStudyId.value = null
                    _statusBanner.value = "Signed in as ${user.fullName} (${user.role})"
                }
                .onFailure { err ->
                    _authError.value = err.localizedMessage ?: "Sign-in failed"
                }
        }
    }

    fun logout() {
        viewModelScope.launch {
            _selectedPatientId.value = null
            _selectedStudyId.value = null
            repository.logout()
            _authError.value = null
        }
    }

    fun setUserActive(userId: String, isActive: Boolean) {
        viewModelScope.launch {
            repository.setUserActive(userId, isActive)
                .onSuccess {
                    _statusBanner.value = if (isActive) "Account activated" else "Account suspended"
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Unable to update account"
                }
        }
    }

    fun selectPortal(portal: AppPortal) {
        viewModelScope.launch {
            repository.setActivePortal(portal)
        }
    }

    fun notifyHmsLocked() {
        _statusBanner.value = "HMS Link settings are locked. Only an Administrator can unlock and configure them."
    }

    fun toggleDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDarkTheme(enabled)
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Admin access required"
                }
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setAppLanguage(language)
                .onSuccess {
                    _statusBanner.value = "Language set to ${language.displayName}"
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Admin access required"
                }
        }
    }

    fun unlockHmsSettings(adminPassword: String) {
        viewModelScope.launch {
            repository.setHmsSettingsLocked(false, adminPassword)
                .onSuccess {
                    _statusBanner.value = "HMS Link settings unlocked for editing"
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Unlock failed"
                }
        }
    }

    fun lockHmsSettings() {
        viewModelScope.launch {
            repository.setHmsSettingsLocked(true)
                .onSuccess {
                    _statusBanner.value = "HMS Link settings locked"
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Lock failed"
                }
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
                .onSuccess {
                    _statusBanner.value = "HMS configuration saved (${config.dataMode.name.replace('_', ' ')})"
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Unable to save HMS configuration"
                }
        }
    }

    fun testEndpoint(config: HmsConnectionConfig) {
        viewModelScope.launch {
            _isTesting.value = true
            _endpointTestResult.value = null
            val saveRes = repository.saveConnectionConfig(config)
            if (saveRes.isFailure) {
                _endpointTestResult.value = EndpointTestResult.Failure(
                    saveRes.exceptionOrNull()?.localizedMessage ?: "Unlock HMS settings to test changes."
                )
            } else {
                val result = repository.testHmsEndpoint(config)
                _endpointTestResult.value = result
            }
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
        val users: List<UserAccountEntity>,
        val ready: Boolean
    )

    private data class InteractionTuple(
        val selectedPatientId: String?,
        val selectedStudyId: String?,
        val statusBanner: String?,
        val authError: String?,
        val isTesting: Boolean,
        val testResult: EndpointTestResult?
    )
}
