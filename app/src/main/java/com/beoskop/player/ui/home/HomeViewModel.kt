package com.beoskop.player.ui.home

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beoskop.player.data.db.VideoWithProgress
import com.beoskop.player.data.repository.VideoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

enum class VideoSortOption(val label: String) {
    NEWEST("Terbaru"),
    TITLE_AZ("Judul A–Z"),
    DURATION_DESC("Durasi"),
    LAST_WATCHED("Terakhir Ditonton")
}

enum class VideoFilterOption(val label: String) {
    ALL("Semua"),
    IN_PROGRESS("Sedang Ditonton"),
    HD_4K("HD / 4K")
}

data class HomeUiState(
    val featuredVideos: List<VideoWithProgress> = emptyList(),
    val continueWatching: List<VideoWithProgress> = emptyList(),
    val recentlyAdded: List<VideoWithProgress> = emptyList(),
    val highDefVideos: List<VideoWithProgress> = emptyList(),
    val allVideos: List<VideoWithProgress> = emptyList(),
    val filteredLibraryVideos: List<VideoWithProgress> = emptyList(),
    val searchResults: List<VideoWithProgress> = emptyList(),
    val searchQuery: String = "",
    val sortOption: VideoSortOption = VideoSortOption.NEWEST,
    val filterOption: VideoFilterOption = VideoFilterOption.ALL,
    val totalSizeBytes: Long = 0L,
    val totalDurationMs: Long = 0L,
    val isScanning: Boolean = false,
    val statusMessage: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: VideoRepository
) : ViewModel() {

    private val isScanning = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val searchQuery = MutableStateFlow("")
    private val sortOption = MutableStateFlow(VideoSortOption.NEWEST)
    private val filterOption = MutableStateFlow(VideoFilterOption.ALL)

    private val baseData = combine(
        repository.continueWatching,
        repository.allVideos,
        isScanning,
        statusMessage
    ) { continueList, allList, scanning, msg ->
        BaseData(continueList, allList, scanning, msg)
    }

    private val queryState = combine(
        searchQuery,
        sortOption,
        filterOption
    ) { q, sort, filter ->
        Triple(q, sort, filter)
    }

    val uiState: StateFlow<HomeUiState> = combine(baseData, queryState) { data, (query, sort, filter) ->
        val all = data.allVideos
        val continueList = data.continueWatching

        // Featured Hero Carousel: up to 5 items (continue watching first, then newest)
        val featured = (continueList + all)
            .distinctBy { it.video.id }
            .take(5)

        val hdVideos = all.filter { item ->
            val shortEdge = minOf(item.video.lebar, item.video.tinggi)
            shortEdge >= 720
        }

        // Apply library filter + sort
        val filtered = all.filter { item ->
            when (filter) {
                VideoFilterOption.ALL -> true
                VideoFilterOption.IN_PROGRESS ->
                    (item.progress?.posisiMs ?: 0L) > 0L && item.progress?.selesai != true
                VideoFilterOption.HD_4K ->
                    minOf(item.video.lebar, item.video.tinggi) >= 720
            }
        }
        val sortedLibrary = when (sort) {
            VideoSortOption.NEWEST -> filtered.sortedByDescending { it.video.tanggalDitambah }
            VideoSortOption.TITLE_AZ -> filtered.sortedBy { it.video.judul.lowercase(Locale.US) }
            VideoSortOption.DURATION_DESC -> filtered.sortedByDescending { it.video.durasiMs }
            VideoSortOption.LAST_WATCHED -> filtered.sortedByDescending {
                it.progress?.terakhirDitonton ?: 0L
            }
        }

        // Apply live search
        val trimmed = query.trim().lowercase(Locale.US)
        val searched = if (trimmed.isEmpty()) {
            all
        } else {
            all.filter { item ->
                val v = item.video
                v.judul.lowercase(Locale.US).contains(trimmed) ||
                    v.namaFile.lowercase(Locale.US).contains(trimmed) ||
                    (trimmed == "4k" && minOf(v.lebar, v.tinggi) >= 2160) ||
                    (trimmed == "1080p" && minOf(v.lebar, v.tinggi) in 1080..1439) ||
                    (trimmed == "hd" && minOf(v.lebar, v.tinggi) >= 720) ||
                    (trimmed == "lanjut" && (item.progress?.posisiMs ?: 0L) > 0L && item.progress?.selesai != true)
            }
        }

        HomeUiState(
            featuredVideos = featured,
            continueWatching = continueList,
            recentlyAdded = all.take(15),
            highDefVideos = hdVideos.take(15),
            allVideos = all,
            filteredLibraryVideos = sortedLibrary,
            searchResults = searched,
            searchQuery = query,
            sortOption = sort,
            filterOption = filter,
            totalSizeBytes = all.sumOf { it.video.ukuranByte },
            totalDurationMs = all.sumOf { it.video.durasiMs },
            isScanning = data.isScanning,
            statusMessage = data.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState()
    )

    init {
        rescanLibrary(silent = true)
    }

    fun hasMediaStorePermission(): Boolean = repository.hasMediaStorePermission()

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setSortOption(option: VideoSortOption) {
        sortOption.value = option
    }

    fun setFilterOption(option: VideoFilterOption) {
        filterOption.value = option
    }

    fun rescanLibrary(silent: Boolean = false) {
        if (isScanning.value) return
        viewModelScope.launch {
            isScanning.value = true
            try {
                val added = repository.rescanAll()
                if (!silent) {
                    statusMessage.value = if (added > 0) {
                        "$added video baru ditemukan"
                    } else {
                        "Library sudah diperbarui"
                    }
                }
            } finally {
                isScanning.value = false
            }
        }
    }

    fun importVideos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            isScanning.value = true
            try {
                val added = repository.importVideos(uris)
                statusMessage.value = if (added > 0) {
                    "$added video ditambahkan ke BEOSKOP"
                } else {
                    "Video sudah ada di library"
                }
            } finally {
                isScanning.value = false
            }
        }
    }

    fun addFolder(treeUri: Uri) {
        viewModelScope.launch {
            isScanning.value = true
            try {
                val added = repository.addAndScanFolder(treeUri)
                statusMessage.value = if (added > 0) {
                    "Folder disimpan • $added video ditemukan"
                } else {
                    "Folder disimpan (belum ada video baru)"
                }
            } finally {
                isScanning.value = false
            }
        }
    }

    fun scanMediaStoreAfterPermission() {
        viewModelScope.launch {
            isScanning.value = true
            try {
                val added = repository.scanMediaStoreNow()
                statusMessage.value = if (added > 0) {
                    "$added video ditemukan dari penyimpanan HP"
                } else {
                    "Pemindaian selesai"
                }
            } finally {
                isScanning.value = false
            }
        }
    }

    fun clearMessage() {
        statusMessage.value = null
    }

    private data class BaseData(
        val continueWatching: List<VideoWithProgress>,
        val allVideos: List<VideoWithProgress>,
        val isScanning: Boolean,
        val statusMessage: String?
    )
}
