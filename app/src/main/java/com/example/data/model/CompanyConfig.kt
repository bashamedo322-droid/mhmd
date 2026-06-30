package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "company_config")
data class CompanyConfig(
    @PrimaryKey val id: Int = 1, // Single row configuration
    val companyNameAr: String,
    val companyNameEn: String,
    val workingHoursStart: String, // HH:mm (e.g., "08:00")
    val workingHoursEnd: String,   // HH:mm (e.g., "16:00")
    val weekendDays: String,       // Comma separated list of weekdays, e.g., "Friday,Saturday"
    val gpsLatitude: Double,       // Simulated office coordinate
    val gpsLongitude: Double,
    val gpsRadiusMeters: Double
)
