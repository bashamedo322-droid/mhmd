package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "department_schedules")
data class DepartmentSchedule(
    @PrimaryKey val departmentId: String, // e.g. "HR", "IT", "Finance", "Operations"
    val departmentNameAr: String,
    val departmentNameEn: String,
    val workingHoursStart: String, // HH:mm (e.g., "08:00")
    val workingHoursEnd: String,   // HH:mm (e.g., "16:00")
    val weekendDays: String        // Comma-separated list of weekdays, e.g., "Friday,Saturday"
)
