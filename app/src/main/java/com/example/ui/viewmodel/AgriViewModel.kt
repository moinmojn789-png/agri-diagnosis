package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.AgriDatabase
import com.example.data.local.DiseaseKnowledgeBase
import com.example.data.local.ScanRecordEntity
import com.example.data.local.ScanRepository
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.AppLanguage
import com.example.data.model.BenchmarkResult
import com.example.data.model.DiagnosisResult
import com.example.data.model.DiseaseInfo
import com.example.data.model.ModelStatusInfo
import com.example.data.model.SampleLeafPreset
import com.example.ml.CropDiseaseClassifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

class AgriViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    val knowledgeBase = DiseaseKnowledgeBase(appContext)
    private val database = AgriDatabase.getInstance(appContext)
    private val scanRepository = ScanRepository(appContext, database.scanRecordDao(), knowledgeBase)
    private val prefsRepository = UserPreferencesRepository(appContext)
    private val classifier = CropDiseaseClassifier(appContext, knowledgeBase)

    val allScans: StateFlow<List<ScanRecordEntity>> = scanRepository.allScans.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val preferences: StateFlow<UserPreferences> = prefsRepository.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences()
    )

    private val _modelStatus = MutableStateFlow(classifier.getModelStatus())
    val modelStatus: StateFlow<ModelStatusInfo> = _modelStatus.asStateFlow()

    private val _livePrediction = MutableStateFlow<DiagnosisResult?>(null)
    val livePrediction: StateFlow<DiagnosisResult?> = _livePrediction.asStateFlow()

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    private val _isBenchmarking = MutableStateFlow(false)
    val isBenchmarking: StateFlow<Boolean> = _isBenchmarking.asStateFlow()

    private val _benchmarkResult = MutableStateFlow<BenchmarkResult?>(null)
    val benchmarkResult: StateFlow<BenchmarkResult?> = _benchmarkResult.asStateFlow()

    private val _isAirplaneModeOn = MutableStateFlow(readAirplaneModeState())
    val isAirplaneModeOn: StateFlow<Boolean> = _isAirplaneModeOn.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val isLiveFrameBusy = AtomicBoolean(false)

    val sampleLeafPresets: List<SampleLeafPreset> = listOf(
        SampleLeafPreset(
            id = "sample_early_blight",
            titleEn = "Tomato Early Blight",
            titleHi = "टमाटर अगेती झुलसा",
            cropHint = "Tomato",
            subtitleEn = "Target spots + yellow halos",
            subtitleHi = "छल्लेदार धब्बे और पीला घेरा",
            drawableRes = R.drawable.img_sample_early_blight_1795710697960
        ),
        SampleLeafPreset(
            id = "sample_corn_rust",
            titleEn = "Corn Common Rust",
            titleHi = "मक्का सामान्य गेरुई",
            cropHint = "Corn (Maize)",
            subtitleEn = "Orange cinnamon pustules",
            subtitleHi = "नारंगी जंग जैसे फफोले",
            drawableRes = R.drawable.img_sample_corn_rust_1795710699468
        ),
        SampleLeafPreset(
            id = "sample_healthy_tomato",
            titleEn = "Healthy Tomato Leaf",
            titleHi = "स्वस्थ टमाटर पत्ती",
            cropHint = "Tomato",
            subtitleEn = "Uniform vibrant chlorophyll",
            subtitleHi = "स्वस्थ एकसमान हरा रंग",
            drawableRes = R.drawable.img_sample_healthy_tomato_1795710695216
        )
    )

    init {
        viewModelScope.launch {
            val savedPrefs = prefsRepository.preferencesFlow.first()
            if (!savedPrefs.customModelPath.isNullOrBlank()) {
                classifier.loadCustomModelFromPath(savedPrefs.customModelPath)
                    .onSuccess { _modelStatus.value = it }
                    .onFailure {
                        prefsRepository.setCustomModelPath(null)
                        _modelStatus.value = classifier.getModelStatus()
                    }
            }
        }
    }

    fun getScanByIdFlow(scanId: Long): Flow<ScanRecordEntity?> = scanRepository.getScanByIdFlow(scanId)

    fun resolveDisease(diseaseId: String): DiseaseInfo? = scanRepository.resolveDiseaseInfo(diseaseId)

    fun refreshAirplaneModeStatus() {
        _isAirplaneModeOn.value = readAirplaneModeState()
    }

    private fun readAirplaneModeState(): Boolean {
        return runCatching {
            Settings.Global.getInt(appContext.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsRepository.setLanguage(language)
        }
    }

    fun setCropHint(crop: String) {
        viewModelScope.launch {
            prefsRepository.setSelectedCropHint(crop)
        }
    }

    fun setLiveScanEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setLiveScanEnabled(enabled)
            if (!enabled) {
                _livePrediction.value = null
            }
        }
    }

    fun analyzeLiveFrame(bitmap: Bitmap) {
        if (!preferences.value.liveScanEnabled) {
            bitmap.recycle()
            return
        }
        if (!isLiveFrameBusy.compareAndSet(false, true)) {
            bitmap.recycle()
            return
        }
        viewModelScope.launch {
            try {
                val result = classifier.classify(bitmap, preferences.value.selectedCropHint)
                _livePrediction.value = result
            } finally {
                bitmap.recycle()
                isLiveFrameBusy.set(false)
            }
        }
    }

    fun captureAndDiagnose(bitmap: Bitmap, onSaved: (Long) -> Unit) {
        if (_isAnalyzing.value) return
        viewModelScope.launch {
            _isAnalyzing.value = true
            try {
                val result = classifier.classify(bitmap, preferences.value.selectedCropHint)
                val savedId = scanRepository.saveDiagnosis(bitmap, result)
                _livePrediction.value = result
                onSaved(savedId)
            } catch (e: Exception) {
                _statusMessage.value = "Analysis error: ${e.message ?: "Unable to process image"}"
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    fun analyzePhotoPickerUri(uri: Uri, onSaved: (Long) -> Unit) {
        if (_isAnalyzing.value) return
        viewModelScope.launch {
            _isAnalyzing.value = true
            try {
                val bitmap = decodeUriToBitmap(uri)
                if (bitmap != null) {
                    val result = classifier.classify(bitmap, preferences.value.selectedCropHint)
                    val savedId = scanRepository.saveDiagnosis(bitmap, result)
                    bitmap.recycle()
                    onSaved(savedId)
                } else {
                    _statusMessage.value = "Could not decode selected image."
                }
            } catch (e: Exception) {
                _statusMessage.value = "Image error: ${e.message ?: "Unsupported photo format"}"
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    fun analyzeSampleLeaf(preset: SampleLeafPreset, onSaved: (Long) -> Unit) {
        if (_isAnalyzing.value) return
        viewModelScope.launch {
            _isAnalyzing.value = true
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    BitmapFactory.decodeResource(appContext.resources, preset.drawableRes)
                }
                if (bitmap != null) {
                    val result = classifier.classify(bitmap, cropFilter = "Auto")
                    val savedId = scanRepository.saveDiagnosis(bitmap, result)
                    bitmap.recycle()
                    onSaved(savedId)
                }
            } catch (e: Exception) {
                _statusMessage.value = "Sample inference error: ${e.message}"
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    fun importCustomTfliteModel(uri: Uri) {
        viewModelScope.launch {
            val displayName = resolveDisplayName(uri)
            classifier.importCustomTfliteModel(uri, displayName)
                .onSuccess { (savedPath, status) ->
                    prefsRepository.setCustomModelPath(savedPath)
                    _modelStatus.value = status
                    _statusMessage.value = "Loaded offline TFLite model: ${status.modelFileName}"
                }
                .onFailure { err ->
                    _statusMessage.value = "Invalid .tflite file: ${err.message ?: "Load failed"}"
                }
        }
    }

    fun resetToBuiltInEngine() {
        viewModelScope.launch {
            prefsRepository.setCustomModelPath(null)
            _modelStatus.value = classifier.resetToBuiltInEngine()
            _statusMessage.value = "Switched to built-in AgriEdge offline engine."
        }
    }

    fun runOfflineBenchmark() {
        if (_isBenchmarking.value) return
        viewModelScope.launch {
            _isBenchmarking.value = true
            refreshAirplaneModeStatus()
            try {
                val bitmaps = withContext(Dispatchers.IO) {
                    sampleLeafPresets.mapNotNull {
                        BitmapFactory.decodeResource(appContext.resources, it.drawableRes)
                    }
                }
                if (bitmaps.isNotEmpty()) {
                    val result = classifier.runOfflineBenchmark(bitmaps)
                    _benchmarkResult.value = result
                    bitmaps.forEach { it.recycle() }
                }
            } catch (e: Exception) {
                _statusMessage.value = "Benchmark failed: ${e.message}"
            } finally {
                _isBenchmarking.value = false
            }
        }
    }

    fun updateFieldNotes(scanId: Long, notes: String) {
        viewModelScope.launch {
            scanRepository.updateFieldNotes(scanId, notes)
            _statusMessage.value = if (preferences.value.language == AppLanguage.HINDI) {
                "खेत के नोट्स सहेजे गए"
            } else {
                "Field notes saved offline"
            }
        }
    }

    fun toggleTreatedStatus(scanId: Long, treated: Boolean) {
        viewModelScope.launch {
            scanRepository.updateTreatedStatus(scanId, treated)
        }
    }

    fun deleteScan(scanId: Long) {
        viewModelScope.launch {
            scanRepository.deleteScan(scanId)
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private suspend fun decodeUriToBitmap(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(appContext.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val maxDim = maxOf(info.size.width, info.size.height)
                if (maxDim > 1024) {
                    val scale = 1024f / maxDim
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
            }
        }.getOrNull()
    }

    override fun onCleared() {
        classifier.close()
        super.onCleared()
    }
}
