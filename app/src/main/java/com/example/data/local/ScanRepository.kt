package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import com.example.data.model.DiagnosisResult
import com.example.data.model.DiseaseInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ScanRepository(
    private val context: Context,
    private val scanRecordDao: ScanRecordDao,
    val knowledgeBase: DiseaseKnowledgeBase
) {
    val allScans: Flow<List<ScanRecordEntity>> = scanRecordDao.getAllScans()

    fun getScanByIdFlow(id: Long): Flow<ScanRecordEntity?> = scanRecordDao.getScanByIdFlow(id)

    fun resolveDiseaseInfo(diseaseId: String): DiseaseInfo? = knowledgeBase.findById(diseaseId)

    suspend fun saveDiagnosis(
        bitmap: Bitmap,
        result: DiagnosisResult
    ): Long = withContext(Dispatchers.IO) {
        val imagePath = saveThumbnailLocally(bitmap)
        val top = result.topPredictions
        val second = top.getOrNull(1)
        val third = top.getOrNull(2)

        val entity = ScanRecordEntity(
            diseaseId = result.primaryDisease.id,
            cropName = result.primaryDisease.crop,
            diseaseName = result.primaryDisease.diseaseName,
            confidence = result.confidence,
            secondLabel = second?.let { "${it.crop} • ${it.label}" } ?: "",
            secondConfidence = second?.confidence ?: 0f,
            thirdLabel = third?.let { "${it.crop} • ${it.label}" } ?: "",
            thirdConfidence = third?.confidence ?: 0f,
            severity = result.primaryDisease.severity.name,
            isHealthy = result.primaryDisease.isHealthy,
            affectedAreaPercent = result.telemetry.affectedAreaPercent,
            chlorophyllPercent = result.telemetry.chlorophyllGreenPercent,
            chlorosisPercent = result.telemetry.chlorosisYellowPercent,
            necrosisPercent = result.telemetry.necrosisBrownPercent,
            rustPercent = result.telemetry.rustOrangePercent,
            inferenceTimeMs = result.inferenceTimeMs,
            engineMode = result.engineMode,
            imagePath = imagePath
        )
        scanRecordDao.insertScan(entity)
    }

    suspend fun updateFieldNotes(scanId: Long, notes: String) {
        scanRecordDao.updateFieldNotes(scanId, notes)
    }

    suspend fun updateTreatedStatus(scanId: Long, treated: Boolean) {
        scanRecordDao.updateTreatedStatus(scanId, treated)
    }

    suspend fun deleteScan(scanId: Long) = withContext(Dispatchers.IO) {
        val existing = scanRecordDao.getScanById(scanId)
        if (existing != null && existing.imagePath.isNotBlank()) {
            runCatching { File(existing.imagePath).delete() }
        }
        scanRecordDao.deleteScanById(scanId)
    }

    private fun saveThumbnailLocally(bitmap: Bitmap): String {
        val scansDir = File(context.filesDir, "scans").apply {
            if (!exists()) mkdirs()
        }
        val file = File(scansDir, "leaf_${System.currentTimeMillis()}.jpg")
        val maxSide = 640
        val scaled = if (bitmap.width > maxSide || bitmap.height > maxSide) {
            val scale = maxSide.toFloat() / maxOf(bitmap.width, bitmap.height)
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        FileOutputStream(file).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
        }
        if (scaled !== bitmap) {
            scaled.recycle()
        }
        return file.absolutePath
    }
}
