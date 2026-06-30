package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "employees")
data class Employee(
    @PrimaryKey val id: String, // UUID or unique id
    val employeeCode: String,   // NX-001, NX-002, etc.
    val nameAr: String,
    val nameEn: String,
    val nationalId: String,
    val departmentAr: String,
    val departmentEn: String,
    val jobTitleAr: String,
    val jobTitleEn: String,
    val branchAr: String,
    val branchEn: String,
    val managerName: String,
    val email: String,
    val phone: String,
    val address: String,
    val basicSalary: Double,
    val allowances: Double,
    val birthDate: String,
    val hireDate: String,
    val status: String,        // Active, Suspended, OnLeave
    val qualification: String,
    val skills: String,         // Comma separated list
    val qrCodeContent: String
)
