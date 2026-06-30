package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "payrolls")
data class Payroll(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val employeeId: String,
    val employeeCode: String,
    val employeeNameAr: String,
    val employeeNameEn: String,
    val departmentAr: String,
    val departmentEn: String,
    val monthYear: String,       // YYYY-MM (e.g., "2026-06")
    val basicSalary: Double,
    val allowances: Double,
    val bonuses: Double,
    val deductions: Double,
    val taxes: Double,
    val netSalary: Double,
    val status: String,          // Paid, Pending, OnHold
    val payDate: String? = null
)
