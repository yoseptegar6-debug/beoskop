package com.beoskop.player.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.beoskop.player.data.model.SubtitleStyle
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.beoskopDataStore: DataStore<Preferences> by preferencesDataStore(name = "beoskop_settings")

data class AppSettings(
    val scannedFolderUris: Set<String> = emptySet(),
    val autoScanMediaStore: Boolean = true,
    val seekStepSeconds: Int = 10,
    val defaultSpeed: Float = 1.0f,
    val subtitleTextSizeSp: Float = 20f,
    val subtitleStyle: SubtitleStyle = SubtitleStyle.SHADOW,
    val subtitleDelayMs: Long = 0L
)

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val SCANNED_FOLDERS = stringSetPreferencesKey("scanned_folder_uris")
        val AUTO_SCAN_MEDIASTORE = booleanPreferencesKey("auto_scan_mediastore")
        val SEEK_STEP_SECONDS = intPreferencesKey("seek_step_seconds")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val SUBTITLE_TEXT_SIZE = floatPreferencesKey("subtitle_text_size")
        val SUBTITLE_STYLE = stringPreferencesKey("subtitle_style")
        val SUBTITLE_DELAY_MS = longPreferencesKey("subtitle_delay_ms")
    }

    val settingsFlow: Flow<AppSettings> = context.beoskopDataStore.data.map { prefs ->
        val styleName = prefs[Keys.SUBTITLE_STYLE] ?: SubtitleStyle.SHADOW.name
        val style = runCatching { SubtitleStyle.valueOf(styleName) }.getOrDefault(SubtitleStyle.SHADOW)
        AppSettings(
            scannedFolderUris = prefs[Keys.SCANNED_FOLDERS] ?: emptySet(),
            autoScanMediaStore = prefs[Keys.AUTO_SCAN_MEDIASTORE] ?: true,
            seekStepSeconds = prefs[Keys.SEEK_STEP_SECONDS] ?: 10,
            defaultSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
            subtitleTextSizeSp = prefs[Keys.SUBTITLE_TEXT_SIZE] ?: 20f,
            subtitleStyle = style,
            subtitleDelayMs = prefs[Keys.SUBTITLE_DELAY_MS] ?: 0L
        )
    }

    suspend fun addScannedFolder(uri: String) {
        context.beoskopDataStore.edit { prefs ->
            val current = prefs[Keys.SCANNED_FOLDERS] ?: emptySet()
            prefs[Keys.SCANNED_FOLDERS] = current + uri
        }
    }

    suspend fun removeScannedFolder(uri: String) {
        context.beoskopDataStore.edit { prefs ->
            val current = prefs[Keys.SCANNED_FOLDERS] ?: emptySet()
            prefs[Keys.SCANNED_FOLDERS] = current - uri
        }
    }

    suspend fun setAutoScanMediaStore(enabled: Boolean) {
        context.beoskopDataStore.edit { it[Keys.AUTO_SCAN_MEDIASTORE] = enabled }
    }

    suspend fun setSeekStepSeconds(seconds: Int) {
        context.beoskopDataStore.edit { it[Keys.SEEK_STEP_SECONDS] = seconds }
    }

    suspend fun setDefaultSpeed(speed: Float) {
        context.beoskopDataStore.edit { it[Keys.DEFAULT_SPEED] = speed }
    }

    suspend fun setSubtitleTextSizeSp(sizeSp: Float) {
        context.beoskopDataStore.edit { it[Keys.SUBTITLE_TEXT_SIZE] = sizeSp.coerceIn(12f, 36f) }
    }

    suspend fun setSubtitleStyle(style: SubtitleStyle) {
        context.beoskopDataStore.edit { it[Keys.SUBTITLE_STYLE] = style.name }
    }

    suspend fun setSubtitleDelayMs(delayMs: Long) {
        context.beoskopDataStore.edit { it[Keys.SUBTITLE_DELAY_MS] = delayMs }
    }
}
