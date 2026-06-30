package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "performance_evaluations")
data class PerformanceEvaluation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val employeeId: String,
    val evaluatorId: String,
    val evaluatorName: String,
    val evaluationPeriod: String, // e.g. "June 2026", "Q2 2026", "Annual 2026"
    val evaluationDate: String,   // yyyy-MM-dd
    val productivityRating: Int,  // 1-5
    val qualityRating: Int,       // 1-5
    val attendanceRating: Int,    // 1-5
    val collaborationRating: Int, // 1-5
    val initiativeRating: Int,    // 1-5
    val averageRating: Float,     // calculated average
    val comments: String,         // Manager general feedback
    val managementNotes: String,  // Confidential management notes
    val employeeFeedback: String = "" // Optional feedback from employee
)
