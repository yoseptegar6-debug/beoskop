package com.beoskop.player.ui.home

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beoskop.player.R
import com.beoskop.player.data.db.GenreEntity
import com.beoskop.player.data.db.KoleksiWithVideos
import com.beoskop.player.data.db.SerialWithEpisodes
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

enum class MediaSortOption(@StringRes val labelRes: Int) {
    NEWEST(R.string.sort_newest),
    TITLE_AZ(R.string.sort_title_az),
    LAST_WATCHED(R.string.sort_last_watched),
    YEAR(R.string.sort_year)
}

data class GenreShelf(
    val genre: GenreEntity,
    val videos: List<VideoWithProgress>
)

data class FilterState(
    val genreId: Long? = null,
    val year: Int? = null,
    val country: String? = null,
    val sort: MediaSortOption = MediaSortOption.NEWEST
)

data class HomeUiState(
    val featuredVideos: List<VideoWithProgress> = emptyList(),
    val continueWatching: List<VideoWithProgress> = emptyList(),
    val recentlyAdded: List<VideoWithProgress> = emptyList(),
    val favorites: List<VideoWithProgress> = emptyList(),
    val genreShelves: List<GenreShelf> = emptyList(),
    val allVideos: List<VideoWithProgress> = emptyList(),
    val filteredFilms: List<VideoWithProgress> = emptyList(),
    val availableFilmYears: List<Int> = emptyList(),
    val availableFilmCountries: List<String> = emptyList(),
    val filmFilter: FilterState = FilterState(),
    val filteredSerials: List<SerialWithEpisodes> = emptyList(),
    val availableSerialYears: List<Int> = emptyList(),
    val availableSerialCountries: List<String> = emptyList(),
    val serialFilter: FilterState = FilterState(),
    val allGenres: List<GenreEntity> = emptyList(),
    val allKoleksi: List<KoleksiWithVideos> = emptyList(),
    val watchlistCount: Int = 0,
    val historyCount: Int = 0,
    val totalSizeBytes: Long = 0L,
    val totalDurationMs: Long = 0L,
    val isDriveConnected: Boolean = false,
    val isOnline: Boolean = true,
    val isScanning: Boolean = false,
    val statusMessage: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: VideoRepository
) : ViewModel() {

    private val isScanning = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val filmFilter = MutableStateFlow(FilterState())
    private val serialFilter = MutableStateFlow(FilterState())

    private val mediaStreams = combine(
        repository.allVideos,
        repository.films,
        repository.serials,
        repository.continueWatching,
        repository.favorites
    ) { all, films, serials, continueList, favs ->
        MediaBundle(all, films, serials, continueList, favs)
    }

    private val metaStreams = combine(
        repository.genres,
        repository.koleksi,
        repository.watchlist,
        repository.history
    ) { genres, koleksi, watchlist, history ->
        MetaBundle(genres, koleksi, watchlist.size, history.size)
    }

    private val controlStreams = combine(
        filmFilter,
        serialFilter,
        isScanning,
        statusMessage,
        combine(repository.settings, repository.networkStatus) { s, n -> s.isDriveConnected to n.isOnline }
    ) { fFilter, sFilter, scanning, msg, (driveConnected, online) ->
        ControlBundle(fFilter, sFilter, scanning, msg, driveConnected, online)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        mediaStreams,
        metaStreams,
        controlStreams
    ) { media, meta, ctrl ->
        val all = media.allVideos
        val featured = (media.continueWatching + all).distinctBy { it.video.id }.take(5)

        // Build genre shelves with >= 3 videos (PRD v1.1 Section 3 & 6)
        val videosByGenreId = mutableMapOf<Long, MutableList<VideoWithProgress>>()
        for (item in all) {
            for (g in item.genres) {
                videosByGenreId.getOrPut(g.id) { mutableListOf() }.add(item)
            }
        }
        val genreShelves = meta.genres
            .mapNotNull { g ->
                val list = videosByGenreId[g.id]
                if (list != null && list.size >= 3) GenreShelf(g, list) else null
            }

        // Film filtering & sorting
        val filmYears = media.films.mapNotNull { it.video.tahun }.distinct().sortedDescending()
        val filmCountries = media.films
            .mapNotNull { it.video.negara?.trim()?.takeIf { c -> c.isNotEmpty() } }
            .distinct()
            .sorted()

        val filteredFilms = media.films
            .filter { item ->
                val matchGenre = ctrl.filmFilter.genreId == null ||
                    item.genres.any { it.id == ctrl.filmFilter.genreId }
                val matchYear = ctrl.filmFilter.year == null || item.video.tahun == ctrl.filmFilter.year
                val matchCountry = ctrl.filmFilter.country == null ||
                    item.video.negara.equals(ctrl.filmFilter.country, ignoreCase = true)
                matchGenre && matchYear && matchCountry
            }
            .let { list ->
                when (ctrl.filmFilter.sort) {
                    MediaSortOption.NEWEST -> list.sortedByDescending { it.video.tanggalDitambah }
                    MediaSortOption.TITLE_AZ -> list.sortedBy { it.video.judul.lowercase(Locale.US) }
                    MediaSortOption.LAST_WATCHED -> list.sortedByDescending { it.progress?.terakhirDitonton ?: 0L }
                    MediaSortOption.YEAR -> list.sortedByDescending { it.video.tahun ?: 0 }
                }
            }

        // Serial filtering & sorting
        val nonEmptySerials = media.serials.filter { it.episodes.isNotEmpty() }
        val serialYears = nonEmptySerials.mapNotNull { it.resolvedYear }.distinct().sortedDescending()
        val serialCountries = nonEmptySerials
            .mapNotNull { it.resolvedCountry }
            .distinct()
            .sorted()

        val filteredSerials = nonEmptySerials
            .filter { s ->
                val matchGenre = ctrl.serialFilter.genreId == null ||
                    s.genres.any { it.id == ctrl.serialFilter.genreId } ||
                    s.episodes.any { ep -> ep.genres.any { it.id == ctrl.serialFilter.genreId } }
                val matchYear = ctrl.serialFilter.year == null || s.resolvedYear == ctrl.serialFilter.year
                val matchCountry = ctrl.serialFilter.country == null ||
                    s.resolvedCountry.equals(ctrl.serialFilter.country, ignoreCase = true)
                matchGenre && matchYear && matchCountry
            }
            .let { list ->
                when (ctrl.serialFilter.sort) {
                    MediaSortOption.NEWEST -> list.sortedByDescending { it.latestAddedAt }
                    MediaSortOption.TITLE_AZ -> list.sortedBy { it.serial.judul.lowercase(Locale.US) }
                    MediaSortOption.LAST_WATCHED -> list.sortedByDescending { it.lastWatchedAt }
                    MediaSortOption.YEAR -> list.sortedByDescending { it.resolvedYear ?: 0 }
                }
            }

        HomeUiState(
            featuredVideos = featured,
            continueWatching = media.continueWatching,
            recentlyAdded = all.take(15),
            favorites = media.favorites,
            genreShelves = genreShelves,
            allVideos = all,
            filteredFilms = filteredFilms,
            availableFilmYears = filmYears,
            availableFilmCountries = filmCountries,
            filmFilter = ctrl.filmFilter,
            filteredSerials = filteredSerials,
            availableSerialYears = serialYears,
            availableSerialCountries = serialCountries,
            serialFilter = ctrl.serialFilter,
            allGenres = meta.genres,
            allKoleksi = meta.koleksi,
            watchlistCount = meta.watchlistCount,
            historyCount = meta.historyCount,
            totalSizeBytes = all.sumOf { it.video.ukuranByte },
            totalDurationMs = all.sumOf { it.video.durasiMs },
            isDriveConnected = ctrl.isDriveConnected,
            isOnline = ctrl.isOnline,
            isScanning = ctrl.isScanning,
            statusMessage = ctrl.statusMessage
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

    fun updateFilmFilter(transform: (FilterState) -> FilterState) {
        filmFilter.value = transform(filmFilter.value)
    }

    fun updateSerialFilter(transform: (FilterState) -> FilterState) {
        serialFilter.value = transform(serialFilter.value)
    }

    fun toggleFavorite(videoId: Long, currentFavorite: Boolean) {
        viewModelScope.launch { repository.toggleFavorite(videoId, currentFavorite) }
    }

    fun createCustomGenre(name: String) {
        viewModelScope.launch { repository.createCustomGenre(name) }
    }

    fun bulkAddGenresToFilms(videoIds: Set<Long>, genreIds: Set<Long>) {
        viewModelScope.launch {
            repository.bulkAddGenresToVideos(videoIds, genreIds)
            statusMessage.value = "${videoIds.size} video updated"
        }
    }

    fun bulkAddGenresToSerials(serialIds: Set<Long>, genreIds: Set<Long>) {
        viewModelScope.launch {
            repository.bulkAddGenresToSerials(serialIds, genreIds)
            statusMessage.value = "${serialIds.size} series updated"
        }
    }

    fun createKoleksi(name: String) {
        viewModelScope.launch {
            val id = repository.createKoleksi(name)
            if (id != null) {
                statusMessage.value = name.trim()
            }
        }
    }

    fun rescanLibrary(silent: Boolean = false) {
        if (isScanning.value) return
        viewModelScope.launch {
            isScanning.value = true
            try {
                val added = repository.rescanAll()
                if (!silent) {
                    statusMessage.value = if (added > 0) "+$added" else "OK"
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
                if (added > 0) statusMessage.value = "+$added"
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
                statusMessage.value = if (added > 0) "+$added" else "OK"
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
                statusMessage.value = if (added > 0) "+$added" else "OK"
            } finally {
                isScanning.value = false
            }
        }
    }

    fun clearMessage() {
        statusMessage.value = null
    }

    private data class MediaBundle(
        val allVideos: List<VideoWithProgress>,
        val films: List<VideoWithProgress>,
        val serials: List<SerialWithEpisodes>,
        val continueWatching: List<VideoWithProgress>,
        val favorites: List<VideoWithProgress>
    )

    private data class MetaBundle(
        val genres: List<GenreEntity>,
        val koleksi: List<KoleksiWithVideos>,
        val watchlistCount: Int,
        val historyCount: Int
    )

    private data class ControlBundle(
        val filmFilter: FilterState,
        val serialFilter: FilterState,
        val isScanning: Boolean,
        val statusMessage: String?,
        val isDriveConnected: Boolean,
        val isOnline: Boolean
    )
}
