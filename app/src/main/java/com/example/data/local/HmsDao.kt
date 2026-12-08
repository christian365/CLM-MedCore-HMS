package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HmsDao {
    @Query("SELECT * FROM patient_records ORDER BY fullName ASC")
    fun observePatientRecords(): Flow<List<PatientRecordEntity>>

    @Query("SELECT COUNT(*) FROM patient_records")
    suspend fun countPatients(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPatientRecords(items: List<PatientRecordEntity>)

    @Query("SELECT * FROM doctor_schedules ORDER BY id ASC")
    fun observeDoctorSchedules(): Flow<List<DoctorScheduleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedules(items: List<DoctorScheduleEntity>)

    @Query("UPDATE doctor_schedules SET status = :status WHERE id = :id")
    suspend fun updateScheduleStatus(id: String, status: String)

    @Query("SELECT * FROM prescriptions ORDER BY CASE WHEN status = 'Pending' THEN 0 ELSE 1 END, id ASC")
    fun observePrescriptions(): Flow<List<PrescriptionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrescriptions(items: List<PrescriptionEntity>)

    @Query("UPDATE prescriptions SET status = :status, doctorNote = :note WHERE id = :id")
    suspend fun updatePrescriptionDecision(id: String, status: String, note: String)

    @Query("SELECT * FROM appointments ORDER BY id DESC")
    fun observeAppointments(): Flow<List<AppointmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppointments(items: List<AppointmentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppointment(item: AppointmentEntity)

    @Query("UPDATE appointments SET status = :status WHERE id = :id")
    suspend fun updateAppointmentStatus(id: String, status: String)

    @Query("SELECT * FROM lab_results ORDER BY id ASC")
    fun observeLabResults(): Flow<List<LabResultEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLabResults(items: List<LabResultEntity>)

    @Query("SELECT * FROM billing_invoices ORDER BY CASE WHEN status = 'Pending' THEN 0 ELSE 1 END, id ASC")
    fun observeBillingInvoices(): Flow<List<BillingInvoiceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillingInvoices(items: List<BillingInvoiceEntity>)

    @Query("UPDATE billing_invoices SET status = :status WHERE id = :id")
    suspend fun updateInvoiceStatus(id: String, status: String)

    @Query("SELECT * FROM radiology_studies ORDER BY studyDate DESC")
    fun observeRadiologyStudies(): Flow<List<RadiologyStudyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRadiologyStudies(items: List<RadiologyStudyEntity>)

    @Query("SELECT * FROM user_accounts ORDER BY CASE WHEN role = 'ADMIN' THEN 0 ELSE 1 END, fullName ASC")
    fun observeUsers(): Flow<List<UserAccountEntity>>

    @Query("SELECT COUNT(*) FROM user_accounts WHERE role = 'ADMIN'")
    suspend fun countAdmins(): Int

    @Query("SELECT * FROM user_accounts WHERE LOWER(username) = LOWER(:identifier) OR LOWER(email) = LOWER(:identifier) LIMIT 1")
    suspend fun findUserByIdentifier(identifier: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE id = :id LIMIT 1")
    suspend fun findUserById(id: String): UserAccountEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserAccountEntity)

    @Query("UPDATE user_accounts SET isActive = :isActive WHERE id = :userId")
    suspend fun updateUserActive(userId: String, isActive: Boolean)
}
