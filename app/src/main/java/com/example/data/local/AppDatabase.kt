package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.*

@Database(
    entities = [
        Employee::class,
        Attendance::class,
        LeaveRequest::class,
        Payroll::class,
        AuditLog::class,
        CompanyConfig::class,
        DepartmentSchedule::class,
        PerformanceEvaluation::class,
        Announcement::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun employeeDao(): EmployeeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nexora_hr_database"
                )
                .fallbackToDestructiveMigration() // safe for local prototype
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
