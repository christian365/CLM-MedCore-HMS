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
        RadiologyStudyEntity::class,
        UserAccountEntity::class
    ],
    version = 2,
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
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
