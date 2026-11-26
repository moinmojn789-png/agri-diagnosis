package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.agriDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "agridiagnose_prefs"
)

data class UserPreferences(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val liveScanEnabled: Boolean = true,
    val selectedCropHint: String = "Auto",
    val customModelPath: String? = null
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val LIVE_SCAN = booleanPreferencesKey("live_scan_enabled")
        val CROP_HINT = stringPreferencesKey("selected_crop_hint")
        val CUSTOM_MODEL_PATH = stringPreferencesKey("custom_model_path")
    }

    val preferencesFlow: Flow<UserPreferences> = context.agriDataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.ENGLISH.code
        UserPreferences(
            language = if (langCode == AppLanguage.HINDI.code) AppLanguage.HINDI else AppLanguage.ENGLISH,
            liveScanEnabled = prefs[Keys.LIVE_SCAN] ?: true,
            selectedCropHint = prefs[Keys.CROP_HINT] ?: "Auto",
            customModelPath = prefs[Keys.CUSTOM_MODEL_PATH]?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.agriDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setLiveScanEnabled(enabled: Boolean) {
        context.agriDataStore.edit { it[Keys.LIVE_SCAN] = enabled }
    }

    suspend fun setSelectedCropHint(crop: String) {
        context.agriDataStore.edit { it[Keys.CROP_HINT] = crop }
    }

    suspend fun setCustomModelPath(path: String?) {
        context.agriDataStore.edit { prefs ->
            if (path.isNullOrBlank()) {
                prefs.remove(Keys.CUSTOM_MODEL_PATH)
            } else {
                prefs[Keys.CUSTOM_MODEL_PATH] = path
            }
        }
    }
}
