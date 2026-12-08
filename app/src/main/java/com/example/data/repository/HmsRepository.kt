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
import com.example.data.preferences.AppPortal
import com.example.data.preferences.HmsConnectionConfig
import com.example.data.preferences.HmsConnectionPreferences
import com.example.data.preferences.HmsDataMode
import com.example.data.remote.AppointmentBookRequest
import com.example.data.remote.HmsNetworkClient
import com.example.data.remote.HmsUrlValidator
import com.example.data.remote.PrescriptionDecisionRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID

sealed interface EndpointTestResult {
    data class Success(val message: String, val latencyMs: Long) : EndpointTestResult
    data class Failure(val message: String) : EndpointTestResult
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

    suspend fun setActivePortal(portal: AppPortal) {
        prefs.setActivePortal(portal)
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        prefs.setDarkTheme(enabled)
    }

    suspend fun saveConnectionConfig(config: HmsConnectionConfig) {
        prefs.saveConfig(config)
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
