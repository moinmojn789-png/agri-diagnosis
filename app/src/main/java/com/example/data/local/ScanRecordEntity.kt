package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_records")
data class ScanRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val diseaseId: String,
    val cropName: String,
    val diseaseName: String,
    val confidence: Float,
    val secondLabel: String,
    val secondConfidence: Float,
    val thirdLabel: String,
    val thirdConfidence: Float,
    val severity: String,
    val isHealthy: Boolean,
    val affectedAreaPercent: Int,
    val chlorophyllPercent: Int,
    val chlorosisPercent: Int,
    val necrosisPercent: Int,
    val rustPercent: Int,
    val inferenceTimeMs: Long,
    val engineMode: String,
    val imagePath: String,
    val fieldNotes: String = "",
    val isTreated: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)
