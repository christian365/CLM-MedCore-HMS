package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "patient_records")
data class PatientRecordEntity(
    @PrimaryKey val id: String,
    val mrn: String,
    val fullName: String,
    val age: Int,
    val gender: String,
    val bloodType: String,
    val wardOrRoom: String,
    val primaryDiagnosis: String,
    val allergies: String,
    val heartRate: Int,
    val bloodPressure: String,
    val spo2: Int,
    val temperatureC: Double,
    val clinicalNotes: String,
    val lastUpdated: String
)

@Entity(tableName = "doctor_schedules")
data class DoctorScheduleEntity(
    @PrimaryKey val id: String,
    val patientId: String,
    val patientName: String,
    val mrn: String,
    val timeSlot: String,
    val department: String,
    val visitType: String,
    val status: String,
    val chiefComplaint: String
)

@Entity(tableName = "prescriptions")
data class PrescriptionEntity(
    @PrimaryKey val id: String,
    val patientId: String,
    val patientName: String,
    val mrn: String,
    val medicationName: String,
    val dosage: String,
    val frequency: String,
    val duration: String,
    val prescribedBy: String,
    val allergyWarning: String?,
    val status: String,
    val doctorNote: String,
    val createdAt: String
)

@Entity(tableName = "appointments")
data class AppointmentEntity(
    @PrimaryKey val id: String,
    val patientName: String,
    val department: String,
    val doctorName: String,
    val dateLabel: String,
    val timeSlot: String,
    val visitType: String,
    val reason: String,
    val status: String
)

@Entity(tableName = "lab_results")
data class LabResultEntity(
    @PrimaryKey val id: String,
    val patientName: String,
    val panelName: String,
    val testName: String,
    val measuredValue: Double,
    val unit: String,
    val minRef: Double,
    val maxRef: Double,
    val referenceRange: String,
    val flag: String,
    val collectedAt: String,
    val clinicianComment: String
)

@Entity(tableName = "billing_invoices")
data class BillingInvoiceEntity(
    @PrimaryKey val id: String,
    val invoiceNumber: String,
    val patientName: String,
    val serviceSummary: String,
    val itemizedDetails: String,
    val totalAmount: Double,
    val insuranceCovered: Double,
    val patientDue: Double,
    val status: String,
    val dueDate: String
)

@Entity(tableName = "radiology_studies")
data class RadiologyStudyEntity(
    @PrimaryKey val id: String,
    val accessionNumber: String,
    val studyInstanceUid: String,
    val patientId: String,
    val patientName: String,
    val mrn: String,
    val modality: String,
    val bodyPart: String,
    val studyTitle: String,
    val studyDate: String,
    val referringPhysician: String,
    val radiologistName: String,
    val status: String,
    val findings: String,
    val impression: String,
    val totalSlices: Int,
    val technicalParams: String,
    val drawableKey: String
)

@Entity(tableName = "user_accounts")
data class UserAccountEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val username: String,
    val email: String,
    val role: String, // ADMIN, DOCTOR, PATIENT, RADIOLOGIST
    val departmentOrMrn: String,
    val passwordSalt: String,
    val passwordHash: String,
    val isActive: Boolean = true,
    val createdAt: String
)

