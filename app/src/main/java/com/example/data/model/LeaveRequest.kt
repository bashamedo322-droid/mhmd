package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "leave_requests")
data class LeaveRequest(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val employeeId: String,
    val employeeCode: String,
    val employeeNameAr: String,
    val employeeNameEn: String,
    val leaveTypeAr: String,
    val leaveTypeEn: String,
    val startDate: String,
    val endDate: String,
    val daysCount: Int,
    val reason: String,
    val status: String,        // Pending, Approved, Rejected
    val requestedDate: String,  // YYYY-MM-DD
    val managerComment: String? = null
)
