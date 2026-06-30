package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "attendance")
data class Attendance(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val employeeId: String,
    val employeeCode: String,
    val employeeNameAr: String,
    val employeeNameEn: String,
    val date: String,            // YYYY-MM-DD
    val checkInTime: String,      // HH:mm:ss
    val checkOutTime: String?,    // HH:mm:ss (null if not checked out yet)
    val checkInLat: Double?,
    val checkInLng: Double?,
    val checkOutLat: Double?,
    val checkOutLng: Double?,
    val workingHours: Double,
    val isLate: Boolean,
    val lateMinutes: Int,
    val isEarlyOut: Boolean,
    val isOvertime: Boolean,
    val overtimeMinutes: Int,
    val status: String           // Present, Late, HalfDay, Absent
)
