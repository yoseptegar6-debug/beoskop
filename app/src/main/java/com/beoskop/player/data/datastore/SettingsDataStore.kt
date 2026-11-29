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
import com.beoskop.player.util.AppLanguage
import com.beoskop.player.util.LocaleHelper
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
    val subtitleDelayMs: Long = 0L,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val recentSearches: List<String> = emptyList(),
    val v1MigrationAnalyzed: Boolean = false,
    // v1.2 settings (Google Drive & TMDB)
    val driveAccountEmail: String? = null,
    val downloadWifiOnly: Boolean = true,
    val tmdbLanguage: String = "id-ID"
) {
    val isDriveConnected: Boolean get() = !driveAccountEmail.isNullOrBlank()
}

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
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches_csv")
        val V1_MIGRATION_ANALYZED = booleanPreferencesKey("v1_migration_analyzed")
        val DRIVE_ACCOUNT_EMAIL = stringPreferencesKey("drive_account_email")
        val DOWNLOAD_WIFI_ONLY = booleanPreferencesKey("download_wifi_only")
        val TMDB_LANGUAGE = stringPreferencesKey("tmdb_language")
    }

    private val searchSeparator = "\u001F"

    val settingsFlow: Flow<AppSettings> = context.beoskopDataStore.data.map { prefs ->
        val styleName = prefs[Keys.SUBTITLE_STYLE] ?: SubtitleStyle.SHADOW.name
        val style = runCatching { SubtitleStyle.valueOf(styleName) }.getOrDefault(SubtitleStyle.SHADOW)
        val langCode = prefs[Keys.APP_LANGUAGE] ?: LocaleHelper.getSavedLanguage(context).code
        val recentRaw = prefs[Keys.RECENT_SEARCHES].orEmpty()
        val recentList = if (recentRaw.isBlank()) {
            emptyList()
        } else {
            recentRaw.split(searchSeparator).filter { it.isNotBlank() }.take(10)
        }

        AppSettings(
            scannedFolderUris = prefs[Keys.SCANNED_FOLDERS] ?: emptySet(),
            autoScanMediaStore = prefs[Keys.AUTO_SCAN_MEDIASTORE] ?: true,
            seekStepSeconds = prefs[Keys.SEEK_STEP_SECONDS] ?: 10,
            defaultSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
            subtitleTextSizeSp = prefs[Keys.SUBTITLE_TEXT_SIZE] ?: 20f,
            subtitleStyle = style,
            subtitleDelayMs = prefs[Keys.SUBTITLE_DELAY_MS] ?: 0L,
            appLanguage = AppLanguage.fromCode(langCode),
            recentSearches = recentList,
            v1MigrationAnalyzed = prefs[Keys.V1_MIGRATION_ANALYZED] ?: false,
            driveAccountEmail = prefs[Keys.DRIVE_ACCOUNT_EMAIL]?.takeIf { it.isNotBlank() },
            downloadWifiOnly = prefs[Keys.DOWNLOAD_WIFI_ONLY] ?: true,
            tmdbLanguage = prefs[Keys.TMDB_LANGUAGE] ?: "id-ID"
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

    suspend fun setAppLanguage(language: AppLanguage) {
        LocaleHelper.saveLanguage(context, language)
        context.beoskopDataStore.edit { it[Keys.APP_LANGUAGE] = language.code }
    }

    suspend fun addRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        context.beoskopDataStore.edit { prefs ->
            val existing = prefs[Keys.RECENT_SEARCHES].orEmpty()
                .split(searchSeparator)
                .filter { it.isNotBlank() && !it.equals(clean, ignoreCase = true) }
            val updated = (listOf(clean) + existing).take(10)
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString(searchSeparator)
        }
    }

    suspend fun removeRecentSearch(query: String) {
        context.beoskopDataStore.edit { prefs ->
            val updated = prefs[Keys.RECENT_SEARCHES].orEmpty()
                .split(searchSeparator)
                .filter { it.isNotBlank() && it != query }
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString(searchSeparator)
        }
    }

    suspend fun clearRecentSearches() {
        context.beoskopDataStore.edit { it.remove(Keys.RECENT_SEARCHES) }
    }

    suspend fun markV1MigrationAnalyzed() {
        context.beoskopDataStore.edit { it[Keys.V1_MIGRATION_ANALYZED] = true }
    }

    suspend fun setDriveAccountEmail(email: String?) {
        context.beoskopDataStore.edit { prefs ->
            if (email.isNullOrBlank()) prefs.remove(Keys.DRIVE_ACCOUNT_EMAIL)
            else prefs[Keys.DRIVE_ACCOUNT_EMAIL] = email.trim()
        }
    }

    suspend fun setDownloadWifiOnly(wifiOnly: Boolean) {
        context.beoskopDataStore.edit { it[Keys.DOWNLOAD_WIFI_ONLY] = wifiOnly }
    }

    suspend fun setTmdbLanguage(language: String) {
        context.beoskopDataStore.edit { it[Keys.TMDB_LANGUAGE] = language }
    }
}
