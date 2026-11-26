package com.example.data.model

import androidx.annotation.DrawableRes

enum class AppLanguage(val code: String, val displayLabel: String) {
    ENGLISH("en", "English"),
    HINDI("hi", "हिंदी")
}

enum class SeverityLevel(val labelEn: String, val labelHi: String) {
    HEALTHY("Healthy", "स्वस्थ"),
    LOW("Low Risk", "कम जोखिम"),
    MODERATE("Moderate", "मध्यम"),
    HIGH("High Risk", "उच्च जोखिम"),
    CRITICAL("Critical", "गंभीर");

    companion object {
        fun fromRaw(raw: String): SeverityLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MODERATE
    }
}

data class DiseaseInfo(
    val id: String,
    val crop: String,
    val cropHi: String,
    val diseaseName: String,
    val diseaseNameHi: String,
    val scientificName: String,
    val severity: SeverityLevel,
    val isHealthy: Boolean,
    val affectedParts: String,
    val symptoms: String,
    val symptomsHi: String,
    val causes: String,
    val organicTreatment: String,
    val chemicalTreatment: String,
    val prevention: String
) {
    fun localizedCrop(lang: AppLanguage): String =
        if (lang == AppLanguage.HINDI && cropHi.isNotBlank()) cropHi else crop

    fun localizedDiseaseName(lang: AppLanguage): String =
        if (lang == AppLanguage.HINDI && diseaseNameHi.isNotBlank()) diseaseNameHi else diseaseName

    fun localizedSymptoms(lang: AppLanguage): String =
        if (lang == AppLanguage.HINDI && symptomsHi.isNotBlank()) symptomsHi else symptoms
}

data class LeafTelemetry(
    val leafCoveragePercent: Int,
    val chlorophyllGreenPercent: Int,
    val chlorosisYellowPercent: Int,
    val necrosisBrownPercent: Int,
    val rustOrangePercent: Int,
    val mildewWhitePercent: Int,
    val affectedAreaPercent: Int,
    val textureVariance: Float
)

data class TopPrediction(
    val diseaseId: String,
    val label: String,
    val crop: String,
    val confidence: Float
)

data class DiagnosisResult(
    val primaryDisease: DiseaseInfo,
    val confidence: Float,
    val topPredictions: List<TopPrediction>,
    val telemetry: LeafTelemetry,
    val inferenceTimeMs: Long,
    val engineMode: String,
    val leafDetected: Boolean
)

data class ModelStatusInfo(
    val engineName: String,
    val isCustomTfliteActive: Boolean,
    val modelFileName: String,
    val modelSizeKb: Long,
    val inputResolution: String,
    val quantization: String,
    val classCount: Int
)

data class BenchmarkResult(
    val runsCompleted: Int,
    val minLatencyMs: Long,
    val avgLatencyMs: Long,
    val maxLatencyMs: Long,
    val passedUnderThreeSeconds: Boolean,
    val engineUsed: String,
    val completedAtMillis: Long
)

data class SampleLeafPreset(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val cropHint: String,
    val subtitleEn: String,
    val subtitleHi: String,
    @DrawableRes val drawableRes: Int
)
