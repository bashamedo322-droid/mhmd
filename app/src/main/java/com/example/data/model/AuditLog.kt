package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "audit_logs")
data class AuditLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actionAr: String,
    val actionEn: String,
    val detailsAr: String,
    val detailsEn: String,
    val timestamp: Long = System.currentTimeMillis(),
    val userName: String,
    val userRole: String
)
