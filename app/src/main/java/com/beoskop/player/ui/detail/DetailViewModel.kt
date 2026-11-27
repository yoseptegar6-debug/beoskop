package com.beoskop.player.ui.detail

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beoskop.player.data.db.VideoWithProgress
import com.beoskop.player.data.repository.VideoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: VideoRepository
) : ViewModel() {

    val videoId: Long = checkNotNull(savedStateHandle.get<Long>("videoId"))

    val videoState: StateFlow<VideoWithProgress?> = repository.observeVideoById(videoId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null
        )

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun rename(newTitle: String) {
        viewModelScope.launch {
            repository.renameVideo(videoId, newTitle)
            _message.value = "Judul diperbarui"
        }
    }

    fun updatePoster(sourceUri: Uri) {
        viewModelScope.launch {
            val ok = repository.updatePoster(videoId, sourceUri)
            _message.value = if (ok) "Poster kustom tersimpan" else "Gagal menyalin gambar poster"
        }
    }

    fun resetPosterToThumbnail() {
        viewModelScope.launch {
            repository.removeCustomPoster(videoId)
            _message.value = "Poster dikembalikan ke thumbnail video"
        }
    }

    fun deleteFromLibrary(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.removeFromLibrary(videoId)
            onDeleted()
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
