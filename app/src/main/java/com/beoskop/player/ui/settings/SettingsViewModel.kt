package com.beoskop.player.ui.settings

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beoskop.player.data.datastore.AppSettings
import com.beoskop.player.data.drive.DriveAuthManager
import com.beoskop.player.data.drive.DriveAuthOutcome
import com.beoskop.player.data.model.SubtitleStyle
import com.beoskop.player.data.repository.VideoRepository
import com.beoskop.player.util.AppLanguage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BulkTmdbProgress(
    val running: Boolean = false,
    val current: Int = 0,
    val total: Int = 0
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: VideoRepository,
    private val driveAuthManager: DriveAuthManager
) : ViewModel() {

    val settings: StateFlow<AppSettings> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AppSettings()
    )

    val totalVideoCount: StateFlow<Int> = repository.allVideos.let { flow ->
        MutableStateFlow(0).also { state ->
            viewModelScope.launch {
                flow.collect { state.value = it.size }
            }
        }
    }

    private val _tmdbApiKey = MutableStateFlow(repository.getTmdbApiKey())
    val tmdbApiKey: StateFlow<String> = _tmdbApiKey.asStateFlow()

    private val _bulkTmdbProgress = MutableStateFlow(BulkTmdbProgress())
    val bulkTmdbProgress: StateFlow<BulkTmdbProgress> = _bulkTmdbProgress.asStateFlow()

    private val _pendingDriveConsent = MutableStateFlow<PendingIntent?>(null)
    val pendingDriveConsent: StateFlow<PendingIntent?> = _pendingDriveConsent.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun hasMediaPermission(): Boolean = repository.hasMediaStorePermission()
    fun hasTmdbKey(): Boolean = repository.hasTmdbApiKey()

    fun connectGoogleDrive() {
        viewModelScope.launch {
            when (val outcome = driveAuthManager.requestAuthorization()) {
                is DriveAuthOutcome.Authorized -> {
                    repository.setDriveConnectedEmail(outcome.email ?: "Google Drive")
                    _message.value = "Google Drive connected"
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    _pendingDriveConsent.value = outcome.pendingIntent
                }
                is DriveAuthOutcome.Failed -> {
                    _message.value = outcome.message
                }
            }
        }
    }

    fun consumePendingConsent() {
        _pendingDriveConsent.value = null
    }

    fun handleDriveConsentResult(data: Intent?) {
        viewModelScope.launch {
            when (val outcome = driveAuthManager.handleConsentResult(data)) {
                is DriveAuthOutcome.Authorized -> {
                    repository.setDriveConnectedEmail(outcome.email ?: "Google Drive")
                    _message.value = "Google Drive connected"
                }
                is DriveAuthOutcome.Failed -> {
                    _message.value = outcome.message
                }
                else -> Unit
            }
        }
    }

    fun disconnectGoogleDrive() {
        viewModelScope.launch {
            repository.disconnectDrive()
            _message.value = "Google Drive disconnected"
        }
    }

    fun setDownloadWifiOnly(wifiOnly: Boolean) {
        viewModelScope.launch { repository.setDownloadWifiOnly(wifiOnly) }
    }

    fun saveTmdbApiKey(apiKey: String) {
        repository.saveTmdbApiKey(apiKey)
        _tmdbApiKey.value = repository.getTmdbApiKey()
        _message.value = "OK"
    }

    fun setTmdbLanguage(lang: String) {
        viewModelScope.launch { repository.setTmdbLanguage(lang) }
    }

    fun startBulkTmdbAutoFill() {
        if (_bulkTmdbProgress.value.running) return
        viewModelScope.launch {
            val videos = repository.allVideos.first()
            if (videos.isEmpty()) return@launch
            _bulkTmdbProgress.value = BulkTmdbProgress(running = true, current = 0, total = videos.size)
            try {
                val summary = repository.bulkAutoFillTmdb(videos) { cur, tot ->
                    _bulkTmdbProgress.value = BulkTmdbProgress(running = true, current = cur, total = tot)
                }
                _message.value = "${summary.updated} updated, ${summary.skipped} skipped"
            } finally {
                _bulkTmdbProgress.value = BulkTmdbProgress(running = false)
            }
        }
    }

    fun addFolder(treeUri: Uri) {
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val added = repository.addAndScanFolder(treeUri)
                _message.value = if (added > 0) "+$added" else "OK"
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun removeFolder(uriString: String) {
        viewModelScope.launch { repository.removeScannedFolder(uriString) }
    }

    fun rescanNow() {
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val added = repository.rescanAll()
                _message.value = if (added > 0) "+$added" else "OK"
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun setAutoScanMediaStore(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoScanMediaStore(enabled) }
    }

    fun setSeekStepSeconds(seconds: Int) {
        viewModelScope.launch { repository.setSeekStepSeconds(seconds) }
    }

    fun setDefaultSpeed(speed: Float) {
        viewModelScope.launch { repository.setDefaultSpeed(speed) }
    }

    fun setSubtitleTextSizeSp(sizeSp: Float) {
        viewModelScope.launch { repository.setSubtitleTextSizeSp(sizeSp) }
    }

    fun setSubtitleStyle(style: SubtitleStyle) {
        viewModelScope.launch { repository.setSubtitleStyle(style) }
    }

    fun adjustSubtitleDelay(deltaMs: Long) {
        viewModelScope.launch {
            repository.setSubtitleDelayMs(settings.value.subtitleDelayMs + deltaMs)
        }
    }

    fun resetSubtitleDelay() {
        viewModelScope.launch { repository.setSubtitleDelayMs(0L) }
    }

    fun setAppLanguage(language: AppLanguage, onApplied: () -> Unit) {
        viewModelScope.launch {
            repository.setAppLanguage(language)
            onApplied()
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
