package com.example.data.local

import android.content.Context
import com.example.data.model.DiseaseInfo
import com.example.data.model.SeverityLevel
import org.json.JSONArray

class DiseaseKnowledgeBase(context: Context) {

    val allDiseases: List<DiseaseInfo>
    private val diseaseById: Map<String, DiseaseInfo>
    val supportedCrops: List<String>

    init {
        val loaded = loadFromAssets(context)
        allDiseases = loaded
        diseaseById = loaded.associateBy { it.id }
        supportedCrops = loaded.map { it.crop }.distinct().sorted()
    }

    fun findById(id: String): DiseaseInfo? = diseaseById[id]

    fun findByIndex(index: Int): DiseaseInfo =
        allDiseases.getOrElse(index.coerceIn(0, (allDiseases.size - 1).coerceAtLeast(0))) {
            allDiseases.first()
        }

    fun getByCrop(crop: String): List<DiseaseInfo> {
        if (crop.isBlank() || crop.equals("Auto", ignoreCase = true) || crop.equals("All", ignoreCase = true)) {
            return allDiseases
        }
        return allDiseases.filter { it.crop.equals(crop, ignoreCase = true) }
    }

    fun search(query: String, cropFilter: String? = null, onlyHealthy: Boolean? = null): List<DiseaseInfo> {
        val trimmed = query.trim().lowercase()
        return allDiseases.filter { item ->
            val matchesCrop = cropFilter.isNullOrBlank() ||
                cropFilter.equals("All", ignoreCase = true) ||
                item.crop.equals(cropFilter, ignoreCase = true)

            val matchesHealth = when (onlyHealthy) {
                true -> item.isHealthy
                false -> !item.isHealthy
                null -> true
            }

            val matchesQuery = trimmed.isEmpty() ||
                item.crop.lowercase().contains(trimmed) ||
                item.cropHi.lowercase().contains(trimmed) ||
                item.diseaseName.lowercase().contains(trimmed) ||
                item.diseaseNameHi.lowercase().contains(trimmed) ||
                item.scientificName.lowercase().contains(trimmed) ||
                item.symptoms.lowercase().contains(trimmed)

            matchesCrop && matchesHealth && matchesQuery
        }
    }

    private fun loadFromAssets(context: Context): List<DiseaseInfo> {
        val jsonText = context.assets.open("disease_info.json").bufferedReader().use { it.readText() }
        val jsonArray = JSONArray(jsonText)
        val result = ArrayList<DiseaseInfo>(jsonArray.length())
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            result.add(
                DiseaseInfo(
                    id = obj.getString("id"),
                    crop = obj.getString("crop"),
                    cropHi = obj.optString("cropHi", obj.getString("crop")),
                    diseaseName = obj.getString("diseaseName"),
                    diseaseNameHi = obj.optString("diseaseNameHi", obj.getString("diseaseName")),
                    scientificName = obj.optString("scientificName", ""),
                    severity = SeverityLevel.fromRaw(obj.optString("severity", "MODERATE")),
                    isHealthy = obj.optBoolean("isHealthy", false),
                    affectedParts = obj.optString("affectedParts", "Foliage"),
                    symptoms = obj.optString("symptoms", ""),
                    symptomsHi = obj.optString("symptomsHi", ""),
                    causes = obj.optString("causes", ""),
                    organicTreatment = obj.optString("organicTreatment", ""),
                    chemicalTreatment = obj.optString("chemicalTreatment", ""),
                    prevention = obj.optString("prevention", "")
                )
            )
        }
        return result
    }
}
