package com.beoskop.player.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beoskop.player.data.datastore.AppSettings
import com.beoskop.player.data.model.SubtitleStyle
import com.beoskop.player.data.repository.VideoRepository
import com.beoskop.player.util.AppLanguage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: VideoRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AppSettings()
    )

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun hasMediaPermission(): Boolean = repository.hasMediaStorePermission()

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
        viewModelScope.launch {
            repository.removeScannedFolder(uriString)
        }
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
            val current = settings.value.subtitleDelayMs
            repository.setSubtitleDelayMs(current + deltaMs)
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
