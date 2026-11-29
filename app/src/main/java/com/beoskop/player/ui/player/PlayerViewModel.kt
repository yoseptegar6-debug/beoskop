package com.beoskop.player.ui.player

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beoskop.player.data.datastore.AppSettings
import com.beoskop.player.data.db.VideoWithProgress
import com.beoskop.player.data.drive.DriveApiClient
import com.beoskop.player.data.drive.DriveAuthManager
import com.beoskop.player.data.model.SubtitleStyle
import com.beoskop.player.data.repository.VideoRepository
import com.beoskop.player.data.scanner.ExternalSubtitleFile
import com.beoskop.player.util.NetworkMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.io.File
import javax.inject.Inject

data class ActiveExternalSubtitle(
    val sourceUri: Uri,
    val preparedUri: Uri,
    val displayName: String,
    val mimeType: String
)

data class PlayerLoadState(
    val videoWithProgress: VideoWithProgress? = null,
    val resolvedMediaUri: Uri? = null,
    val isDriveStream: Boolean = false,
    val offlineBlocked: Boolean = false,
    val nextEpisode: VideoWithProgress? = null,
    val autoSubtitles: List<ExternalSubtitleFile> = emptyList(),
    val activeExternalSubtitle: ActiveExternalSubtitle? = null,
    val subtitleDelayMs: Long = 0L,
    val isReadyToInit: Boolean = false
)

@HiltViewModel
class PlayerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: VideoRepository,
    val okHttpClient: OkHttpClient,
    val driveAuthManager: DriveAuthManager,
    private val driveApiClient: DriveApiClient,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    val videoId: Long = checkNotNull(savedStateHandle.get<Long>("videoId"))

    val settings: StateFlow<AppSettings> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AppSettings()
    )

    private val _loadState = MutableStateFlow(PlayerLoadState())
    val loadState: StateFlow<PlayerLoadState> = _loadState.asStateFlow()

    init {
        viewModelScope.launch {
            val currentSettings = repository.settings.first()
            val item = repository.getVideoById(videoId)
            val nextEp = repository.getNextEpisodeInSerial(videoId)

            val video = item?.video
            val isOnline = networkMonitor.currentStatus().isOnline

            var resolvedUri: Uri? = null
            var isDriveStream = false
            var offlineBlocked = false

            if (video != null) {
                when {
                    !video.isDrive -> {
                        resolvedUri = Uri.parse(video.uri)
                    }
                    video.isDownloadedLocal -> {
                        val local = video.pathLokal!!
                        resolvedUri = if (local.startsWith("content://")) Uri.parse(local) else Uri.fromFile(File(local))
                    }
                    !isOnline -> {
                        offlineBlocked = true
                    }
                    !video.driveFileId.isNullOrBlank() -> {
                        resolvedUri = Uri.parse(driveApiClient.mediaDownloadUrl(video.driveFileId))
                        isDriveStream = true
                    }
                }
            }

            val autoSubs = if (video != null && (!video.isDrive || isOnline)) {
                repository.findMatchingSubtitles(video)
            } else emptyList()

            val firstSub = autoSubs.firstOrNull()
            val activeExt = if (firstSub != null) {
                val prepared = repository.prepareSubtitleUri(
                    uri = firstSub.uri,
                    mimeType = firstSub.mimeType,
                    delayMs = currentSettings.subtitleDelayMs
                )
                ActiveExternalSubtitle(
                    sourceUri = firstSub.uri,
                    preparedUri = prepared,
                    displayName = firstSub.displayName,
                    mimeType = firstSub.mimeType
                )
            } else null

            _loadState.value = PlayerLoadState(
                videoWithProgress = item,
                resolvedMediaUri = resolvedUri,
                isDriveStream = isDriveStream,
                offlineBlocked = offlineBlocked,
                nextEpisode = nextEp,
                autoSubtitles = autoSubs,
                activeExternalSubtitle = activeExt,
                subtitleDelayMs = currentSettings.subtitleDelayMs,
                isReadyToInit = true
            )
        }
    }

    fun saveProgress(positionMs: Long, durationMs: Long) {
        viewModelScope.launch {
            repository.saveProgress(videoId, positionMs, durationMs)
        }
    }

    fun updateMetadata(durationMs: Long, width: Int, height: Int) {
        viewModelScope.launch {
            repository.updateVideoMetadataFromPlayer(videoId, durationMs, width, height)
        }
    }

    fun selectManualSubtitle(uri: Uri) {
        viewModelScope.launch {
            val name = repository.getDisplayName(uri)
            val mime = repository.detectSubtitleMimeType(name)
            val delay = _loadState.value.subtitleDelayMs
            val prepared = repository.prepareSubtitleUri(uri, mime, delay)
            _loadState.update { state ->
                val newEntry = ExternalSubtitleFile(uri, name, mime)
                val updatedList = (state.autoSubtitles + newEntry).distinctBy { it.uri }
                state.copy(
                    autoSubtitles = updatedList,
                    activeExternalSubtitle = ActiveExternalSubtitle(
                        sourceUri = uri,
                        preparedUri = prepared,
                        displayName = name,
                        mimeType = mime
                    )
                )
            }
        }
    }

    fun selectExternalSubtitle(sub: ExternalSubtitleFile?) {
        viewModelScope.launch {
            if (sub == null) {
                _loadState.update { it.copy(activeExternalSubtitle = null) }
                return@launch
            }
            val delay = _loadState.value.subtitleDelayMs
            val prepared = repository.prepareSubtitleUri(sub.uri, sub.mimeType, delay)
            _loadState.update {
                it.copy(
                    activeExternalSubtitle = ActiveExternalSubtitle(
                        sourceUri = sub.uri,
                        preparedUri = prepared,
                        displayName = sub.displayName,
                        mimeType = sub.mimeType
                    )
                )
            }
        }
    }

    fun adjustSubtitleDelay(deltaMs: Long) {
        applySubtitleDelay(_loadState.value.subtitleDelayMs + deltaMs)
    }

    fun resetSubtitleDelay() {
        applySubtitleDelay(0L)
    }

    private fun applySubtitleDelay(newDelayMs: Long) {
        viewModelScope.launch {
            repository.setSubtitleDelayMs(newDelayMs)
            val active = _loadState.value.activeExternalSubtitle
            val updatedActive = if (active != null) {
                val prepared = repository.prepareSubtitleUri(active.sourceUri, active.mimeType, newDelayMs)
                active.copy(preparedUri = prepared)
            } else null
            _loadState.update {
                it.copy(
                    subtitleDelayMs = newDelayMs,
                    activeExternalSubtitle = updatedActive
                )
            }
        }
    }

    fun setSubtitleTextSize(sizeSp: Float) {
        viewModelScope.launch { repository.setSubtitleTextSizeSp(sizeSp) }
    }

    fun setSubtitleStyle(style: SubtitleStyle) {
        viewModelScope.launch { repository.setSubtitleStyle(style) }
    }
}
