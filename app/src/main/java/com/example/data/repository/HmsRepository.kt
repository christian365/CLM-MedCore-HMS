package com.example.data.repository

import com.example.data.local.AppointmentEntity
import com.example.data.local.BillingInvoiceEntity
import com.example.data.local.DoctorScheduleEntity
import com.example.data.local.HmsDao
import com.example.data.local.HmsSeedData
import com.example.data.local.LabResultEntity
import com.example.data.local.PatientRecordEntity
import com.example.data.local.PrescriptionEntity
import com.example.data.local.RadiologyStudyEntity
import com.example.data.local.UserAccountEntity
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.AppPortal
import com.example.data.preferences.HmsConnectionConfig
import com.example.data.preferences.HmsConnectionPreferences
import com.example.data.preferences.HmsDataMode
import com.example.data.remote.AppointmentBookRequest
import com.example.data.remote.HmsNetworkClient
import com.example.data.remote.HmsUrlValidator
import com.example.data.remote.PrescriptionDecisionRequest
import com.example.data.security.PasswordHasher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed interface EndpointTestResult {
    data class Success(val message: String, val latencyMs: Long) : EndpointTestResult
    data class Failure(val message: String) : EndpointTestResult
}

enum class UserRole(val label: String) {
    ADMIN("Administrator (Super User)"),
    DOCTOR("Doctor"),
    PATIENT("Patient"),
    RADIOLOGIST("Radiologist")
}

class HmsRepository(
    private val dao: HmsDao,
    private val prefs: HmsConnectionPreferences
) {
    val connectionConfig: Flow<HmsConnectionConfig> = prefs.configFlow
    val patientRecords: Flow<List<PatientRecordEntity>> = dao.observePatientRecords()
    val doctorSchedules: Flow<List<DoctorScheduleEntity>> = dao.observeDoctorSchedules()
    val prescriptions: Flow<List<PrescriptionEntity>> = dao.observePrescriptions()
    val appointments: Flow<List<AppointmentEntity>> = dao.observeAppointments()
    val labResults: Flow<List<LabResultEntity>> = dao.observeLabResults()
    val billingInvoices: Flow<List<BillingInvoiceEntity>> = dao.observeBillingInvoices()
    val radiologyStudies: Flow<List<RadiologyStudyEntity>> = dao.observeRadiologyStudies()
    val userAccounts: Flow<List<UserAccountEntity>> = dao.observeUsers()

    suspend fun ensureSeeded() {
        if (dao.countPatients() == 0) {
            dao.insertPatientRecords(HmsSeedData.patients)
            dao.insertSchedules(HmsSeedData.schedules)
            dao.insertPrescriptions(HmsSeedData.prescriptions)
            dao.insertAppointments(HmsSeedData.appointments)
            dao.insertLabResults(HmsSeedData.labResults)
            dao.insertBillingInvoices(HmsSeedData.invoices)
            dao.insertRadiologyStudies(HmsSeedData.radiologyStudies)
        }
    }

    suspend fun registerUser(
        fullName: String,
        username: String,
        email: String,
        role: UserRole,
        departmentOrMrn: String,
        password: String,
        requestedByAdmin: Boolean,
        autoSignIn: Boolean = true
    ): Result<UserAccountEntity> {
        val cleanName = fullName.trim()
        val cleanUser = username.trim()
        val cleanEmail = email.trim()
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Enter full name."))
        if (cleanUser.length < 3) return Result.failure(IllegalArgumentException("Username must be at least 3 characters."))
        if (!cleanEmail.contains("@")) return Result.failure(IllegalArgumentException("Enter a valid email address."))
        if (password.length < 6) return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))

        val adminCount = dao.countAdmins()
        if (role == UserRole.ADMIN && adminCount > 0 && !requestedByAdmin) {
            return Result.failure(IllegalStateException("A Super-User Administrator already exists. Only an existing Administrator can create another Admin."))
        }
        if (dao.findUserByIdentifier(cleanUser) != null || dao.findUserByIdentifier(cleanEmail) != null) {
            return Result.failure(IllegalStateException("An account with that username or email already exists."))
        }

        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password.toCharArray(), salt)
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val user = UserAccountEntity(
            id = "usr-${UUID.randomUUID().toString().take(8)}",
            fullName = cleanName,
            username = cleanUser,
            email = cleanEmail,
            role = role.name,
            departmentOrMrn = departmentOrMrn.trim().ifBlank {
                when (role) {
                    UserRole.ADMIN -> "IT & HMS Administration"
                    UserRole.DOCTOR -> "Internal Medicine"
                    UserRole.RADIOLOGIST -> "Diagnostic Radiology"
                    UserRole.PATIENT -> "MRN-NEW"
                }
            },
            passwordSalt = salt,
            passwordHash = hash,
            isActive = true,
            createdAt = dateStr
        )
        dao.insertUser(user)
        if (autoSignIn) {
            prefs.setLoggedInUserId(user.id)
            prefs.setActivePortal(defaultPortalForRole(role.name))
        }
        return Result.success(user)
    }

    suspend fun login(identifier: String, password: String): Result<UserAccountEntity> {
        val cleanId = identifier.trim()
        if (cleanId.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter username/email and password."))
        }
        val user = dao.findUserByIdentifier(cleanId)
            ?: return Result.failure(IllegalArgumentException("Account not found."))
        if (!user.isActive) {
            return Result.failure(IllegalStateException("This account has been deactivated by the Administrator."))
        }
        val valid = PasswordHasher.verifyPassword(password.toCharArray(), user.passwordSalt, user.passwordHash)
        if (!valid) {
            return Result.failure(IllegalArgumentException("Invalid credentials."))
        }
        prefs.setLoggedInUserId(user.id)
        prefs.setActivePortal(defaultPortalForRole(user.role))
        return Result.success(user)
    }

    suspend fun logout() {
        prefs.setLoggedInUserId(null)
    }

    suspend fun setUserActive(targetUserId: String, isActive: Boolean): Result<Unit> {
        val admin = requireAdminSession().getOrElse { return Result.failure(it) }
        if (admin.id == targetUserId && !isActive) {
            return Result.failure(IllegalStateException("You cannot deactivate your own active Super-User account."))
        }
        dao.updateUserActive(targetUserId, isActive)
        return Result.success(Unit)
    }

    suspend fun setActivePortal(portal: AppPortal) {
        if (portal == AppPortal.ADMIN) {
            val user = getCurrentUser()
            if (user?.role != UserRole.ADMIN.name) return
        }
        prefs.setActivePortal(portal)
    }

    suspend fun setDarkTheme(enabled: Boolean): Result<Unit> {
        requireAdminSession().getOrElse { return Result.failure(it) }
        prefs.setDarkTheme(enabled)
        return Result.success(Unit)
    }

    suspend fun setAppLanguage(language: AppLanguage): Result<Unit> {
        requireAdminSession().getOrElse { return Result.failure(it) }
        prefs.setAppLanguage(language)
        return Result.success(Unit)
    }

    suspend fun setHmsSettingsLocked(locked: Boolean, adminPassword: String? = null): Result<Unit> {
        val admin = requireAdminSession().getOrElse { return Result.failure(it) }
        if (!locked) {
            if (adminPassword.isNullOrBlank()) {
                return Result.failure(IllegalArgumentException("Enter Administrator password to unlock HMS Link settings."))
            }
            val ok = PasswordHasher.verifyPassword(adminPassword.toCharArray(), admin.passwordSalt, admin.passwordHash)
            if (!ok) {
                return Result.failure(IllegalArgumentException("Incorrect Administrator password."))
            }
        }
        prefs.setHmsSettingsLocked(locked)
        return Result.success(Unit)
    }

    suspend fun saveConnectionConfig(config: HmsConnectionConfig): Result<Unit> {
        requireAdminSession().getOrElse { return Result.failure(it) }
        val current = prefs.configFlow.first()
        if (current.isHmsSettingsLocked) {
            return Result.failure(IllegalStateException("HMS Link settings are locked. Unlock them first as Administrator."))
        }
        prefs.saveConfig(config.copy(isHmsSettingsLocked = current.isHmsSettingsLocked))
        return Result.success(Unit)
    }

    private suspend fun getCurrentUser(): UserAccountEntity? {
        val uid = prefs.configFlow.first().loggedInUserId ?: return null
        return dao.findUserById(uid)
    }

    private suspend fun requireAdminSession(): Result<UserAccountEntity> {
        val user = getCurrentUser()
            ?: return Result.failure(IllegalStateException("Administrator sign-in required."))
        if (user.role != UserRole.ADMIN.name || !user.isActive) {
            return Result.failure(IllegalStateException("Restricted to Super-User Administrator."))
        }
        return Result.success(user)
    }

    private fun defaultPortalForRole(role: String): AppPortal = when (role) {
        UserRole.ADMIN.name -> AppPortal.ADMIN
        UserRole.PATIENT.name -> AppPortal.PATIENT
        UserRole.RADIOLOGIST.name -> AppPortal.RADIOLOGY
        else -> AppPortal.DOCTOR
    }

    suspend fun updateScheduleStatus(scheduleId: String, newStatus: String) {
        dao.updateScheduleStatus(scheduleId, newStatus)
    }

    suspend fun decidePrescription(prescriptionId: String, status: String, note: String): Result<Unit> {
        val config = prefs.configFlow.first()
        if (config.dataMode == HmsDataMode.LIVE_HMS) {
            runCatching {
                val api = HmsNetworkClient.createService(config.buildHmsBaseUrl(), config.apiToken)
                val response = api.submitPrescriptionDecision(
                    prescriptionId,
                    PrescriptionDecisionRequest(status = status, note = note)
                )
                if (!response.isSuccessful) {
                    return Result.failure(IllegalStateException("HMS returned HTTP ${response.code()}"))
                }
            }.onFailure {
                return Result.failure(it)
            }
        }
        dao.updatePrescriptionDecision(prescriptionId, status, note)
        return Result.success(Unit)
    }

    suspend fun bookAppointment(
        patientName: String,
        department: String,
        doctorName: String,
        dateLabel: String,
        timeSlot: String,
        visitType: String,
        reason: String
    ): Result<Unit> {
        val config = prefs.configFlow.first()
        val newEntity = AppointmentEntity(
            id = "apt-${UUID.randomUUID().toString().take(8)}",
            patientName = patientName,
            department = department,
            doctorName = doctorName,
            dateLabel = dateLabel,
            timeSlot = timeSlot,
            visitType = visitType,
            reason = reason.ifBlank { "General clinical consultation" },
            status = "Confirmed"
        )
        if (config.dataMode == HmsDataMode.LIVE_HMS) {
            val remoteResult = runCatching {
                val api = HmsNetworkClient.createService(config.buildHmsBaseUrl(), config.apiToken)
                api.bookAppointment(
                    AppointmentBookRequest(
                        patientName = patientName,
                        department = department,
                        doctorName = doctorName,
                        dateLabel = dateLabel,
                        timeSlot = timeSlot,
                        visitType = visitType,
                        reason = newEntity.reason
                    )
                )
            }
            val response = remoteResult.getOrElse { return Result.failure(it) }
            if (!response.isSuccessful) {
                return Result.failure(IllegalStateException("HMS returned HTTP ${response.code()}"))
            }
            dao.insertAppointment(response.body() ?: newEntity)
            return Result.success(Unit)
        }
        dao.insertAppointment(newEntity)
        return Result.success(Unit)
    }

    suspend fun cancelAppointment(id: String) {
        dao.updateAppointmentStatus(id, "Cancelled")
    }

    suspend fun payInvoice(invoiceId: String): Result<Unit> {
        val config = prefs.configFlow.first()
        if (config.dataMode == HmsDataMode.LIVE_HMS) {
            val res = runCatching {
                HmsNetworkClient.createService(config.buildHmsBaseUrl(), config.apiToken)
                    .payInvoice(invoiceId)
            }.getOrElse { return Result.failure(it) }
            if (!res.isSuccessful) {
                return Result.failure(IllegalStateException("HMS returned HTTP ${res.code()}"))
            }
        }
        dao.updateInvoiceStatus(invoiceId, "Paid")
        return Result.success(Unit)
    }

    suspend fun testHmsEndpoint(config: HmsConnectionConfig): EndpointTestResult {
        requireAdminSession().getOrElse {
            return EndpointTestResult.Failure(it.localizedMessage ?: "Admin privileges required.")
        }
        val validationError = HmsUrlValidator.validateHostAndPort(config.hmsHost, config.hmsApiPort)
        if (validationError != null) {
            return EndpointTestResult.Failure(validationError)
        }
        if (!config.useHttps) {
            return EndpointTestResult.Failure(
                "TLS is disabled. Enable HTTPS for clinical data transmission (Android blocks cleartext HTTP by default)."
            )
        }
        val start = System.currentTimeMillis()
        return try {
            val api = HmsNetworkClient.createService(config.buildHmsBaseUrl(), config.apiToken)
            val response = api.checkHealth()
            val elapsed = System.currentTimeMillis() - start
            if (response.isSuccessful) {
                val body = response.body()
                EndpointTestResult.Success(
                    message = "Connected to HMS v${body?.version ?: "1.0"} (PACS: ${if (body?.pacsConnected == true) "Online" else "Standby"})",
                    latencyMs = elapsed
                )
            } else {
                EndpointTestResult.Failure("Endpoint reachable, returned HTTP ${response.code()}")
            }
        } catch (e: Exception) {
            EndpointTestResult.Failure(e.localizedMessage ?: "Unable to reach HMS endpoint")
        }
    }

    suspend fun syncFromLiveServer(): Result<String> {
        requireAdminSession().getOrElse { return Result.failure(it) }
        val config = prefs.configFlow.first()
        val validationError = HmsUrlValidator.validateHostAndPort(config.hmsHost, config.hmsApiPort)
        if (validationError != null) return Result.failure(IllegalArgumentException(validationError))
        if (!config.useHttps) {
            return Result.failure(IllegalStateException("HTTPS/TLS must be enabled to sync live clinical data."))
        }
        return runCatching {
            val api = HmsNetworkClient.createService(config.buildHmsBaseUrl(), config.apiToken)
            val patients = api.getPatients()
            val schedules = api.getDoctorSchedule()
            val rxs = api.getPrescriptions()
            val labs = api.getLabResults()
            val invoices = api.getInvoices()
            val studies = api.getRadiologyStudies()
            val appts = api.getAppointments()

            patients.body()?.let { dao.insertPatientRecords(it) }
            schedules.body()?.let { dao.insertSchedules(it) }
            rxs.body()?.let { dao.insertPrescriptions(it) }
            labs.body()?.let { dao.insertLabResults(it) }
            invoices.body()?.let { dao.insertBillingInvoices(it) }
            studies.body()?.let { dao.insertRadiologyStudies(it) }
            appts.body()?.let { dao.insertAppointments(it) }
            "Synced clinical records from ${config.hmsHost}:${config.hmsApiPort}"
        }
    }
}
