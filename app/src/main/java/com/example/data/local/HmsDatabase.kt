package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PatientRecordEntity::class,
        DoctorScheduleEntity::class,
        PrescriptionEntity::class,
        AppointmentEntity::class,
        LabResultEntity::class,
        BillingInvoiceEntity::class,
        RadiologyStudyEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HmsDatabase : RoomDatabase() {
    abstract fun hmsDao(): HmsDao

    companion object {
        @Volatile
        private var INSTANCE: HmsDatabase? = null

        fun getInstance(context: Context): HmsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HmsDatabase::class.java,
                    "medcore_hms.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
