package com.eyecare.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.eyecare.app.data.local.dao.DoseDao
import com.eyecare.app.data.local.dao.MedicationDao
import com.eyecare.app.data.local.dao.ScheduleDao
import com.eyecare.app.data.local.entity.MedicationDoseEntity
import com.eyecare.app.data.local.entity.MedicationEntity
import com.eyecare.app.data.local.entity.MedicationScheduleEntity

@Database(
    entities = [
        MedicationEntity::class,
        MedicationScheduleEntity::class,
        MedicationDoseEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class EyeCareDatabase : RoomDatabase() {
    abstract fun medicationDao(): MedicationDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun doseDao(): DoseDao

    companion object {
        private const val DATABASE_NAME = "eyecare_medication.db"

        @Volatile
        private var instance: EyeCareDatabase? = null

        fun getInstance(context: Context): EyeCareDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }
        }

        private fun buildDatabase(context: Context): EyeCareDatabase {
            return Room.databaseBuilder(
                context,
                EyeCareDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
                .addCallback(object : Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        DatabaseMigrations.enableForeignKeys(db)
                    }
                })
                .build()
        }
    }
}
