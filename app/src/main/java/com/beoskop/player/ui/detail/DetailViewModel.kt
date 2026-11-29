package com.beoskop.player.ui.detail

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beoskop.player.data.db.GenreEntity
import com.beoskop.player.data.db.KoleksiWithVideos
import com.beoskop.player.data.db.SerialWithEpisodes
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
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), null)

    val allGenres: StateFlow<List<GenreEntity>> = repository.genres
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val allSerials: StateFlow<List<SerialWithEpisodes>> = repository.serials
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val allKoleksi: StateFlow<List<KoleksiWithVideos>> = repository.koleksi
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val memberKoleksiIds: StateFlow<List<Long>> = repository.observeKoleksiIdsForVideo(videoId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun rename(newTitle: String) {
        viewModelScope.launch {
            repository.renameVideo(videoId, newTitle)
            _message.value = "OK"
        }
    }

    fun updatePoster(sourceUri: Uri) {
        viewModelScope.launch {
            val ok = repository.updatePoster(videoId, sourceUri)
            if (ok) _message.value = "OK"
        }
    }

    fun resetPosterToThumbnail() {
        viewModelScope.launch {
            repository.removeCustomPoster(videoId)
            _message.value = "OK"
        }
    }

    fun toggleFavorite() {
        val current = videoState.value?.video ?: return
        viewModelScope.launch { repository.toggleFavorite(videoId, current.favorit) }
    }

    fun toggleWatchlist() {
        val current = videoState.value?.video ?: return
        viewModelScope.launch { repository.toggleWatchlist(videoId, current.daftarTonton) }
    }

    fun setGenres(genreIds: Set<Long>) {
        viewModelScope.launch { repository.setVideoGenres(videoId, genreIds) }
    }

    fun createCustomGenre(name: String) {
        viewModelScope.launch { repository.createCustomGenre(name) }
    }

    fun saveMetadata(
        year: Int?,
        country: String?,
        isSerial: Boolean,
        selectedSerialId: Long?,
        newSerialTitle: String,
        season: Int,
        episode: Int
    ) {
        viewModelScope.launch {
            repository.updateVideoYearAndCountry(videoId, year, country)
            if (isSerial) {
                repository.assignVideoToSerial(
                    videoId = videoId,
                    serialTitleOrExistingId = selectedSerialId to newSerialTitle,
                    season = season,
                    episode = episode
                )
            } else {
                repository.convertVideoToFilm(videoId)
            }
            _message.value = "OK"
        }
    }

    fun toggleKoleksiMembership(koleksiId: Long, currentlyIn: Boolean) {
        viewModelScope.launch { repository.toggleVideoInKoleksi(koleksiId, videoId, currentlyIn) }
    }

    fun createKoleksiAndAdd(name: String) {
        viewModelScope.launch {
            repository.createKoleksi(name, initialVideoIds = listOf(videoId))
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
