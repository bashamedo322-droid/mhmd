package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "announcements")
data class Announcement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titleAr: String,
    val titleEn: String,
    val contentAr: String,
    val contentEn: String,
    val postedDate: String,    // yyyy-MM-dd HH:mm
    val authorNameAr: String,
    val authorNameEn: String,
    val priority: String = "Normal" // "Normal", "Important", "Urgent"
)
