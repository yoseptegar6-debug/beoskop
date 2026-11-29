package com.beoskop.player.data.repository

import android.net.Uri
import com.beoskop.player.data.datastore.AppSettings
import com.beoskop.player.data.datastore.SettingsDataStore
import com.beoskop.player.data.db.GenreEntity
import com.beoskop.player.data.db.KoleksiEntity
import com.beoskop.player.data.db.KoleksiVideoCrossRef
import com.beoskop.player.data.db.KoleksiWithVideos
import com.beoskop.player.data.db.MediaJenis
import com.beoskop.player.data.db.ProgressEntity
import com.beoskop.player.data.db.SerialEntity
import com.beoskop.player.data.db.SerialGenreCrossRef
import com.beoskop.player.data.db.SerialWithEpisodes
import com.beoskop.player.data.db.VideoDao
import com.beoskop.player.data.db.VideoEntity
import com.beoskop.player.data.db.VideoGenreCrossRef
import com.beoskop.player.data.db.VideoWithProgress
import com.beoskop.player.data.model.SubtitleStyle
import com.beoskop.player.data.scanner.ExternalSubtitleFile
import com.beoskop.player.data.scanner.VideoScanner
import com.beoskop.player.util.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VideoRepository @Inject constructor(
    private val videoDao: VideoDao,
    private val scanner: VideoScanner,
    private val settingsDataStore: SettingsDataStore
) {
    val allVideos: Flow<List<VideoWithProgress>> = videoDao.observeAllVideos()
    val films: Flow<List<VideoWithProgress>> = videoDao.observeFilms()
    val serials: Flow<List<SerialWithEpisodes>> = videoDao.observeAllSerials()
    val continueWatching: Flow<List<VideoWithProgress>> = videoDao.observeContinueWatching()
    val favorites: Flow<List<VideoWithProgress>> = videoDao.observeFavorites()
    val watchlist: Flow<List<VideoWithProgress>> = videoDao.observeWatchlist()
    val history: Flow<List<VideoWithProgress>> = videoDao.observeHistory()
    val genres: Flow<List<GenreEntity>> = videoDao.observeAllGenres()
    val koleksi: Flow<List<KoleksiWithVideos>> = videoDao.observeAllKoleksi()
    val settings: Flow<AppSettings> = settingsDataStore.settingsFlow

    fun observeVideoById(id: Long): Flow<VideoWithProgress?> = videoDao.observeVideoById(id)
    fun observeSerialById(serialId: Long): Flow<SerialWithEpisodes?> = videoDao.observeSerialById(serialId)
    fun observeKoleksiById(koleksiId: Long): Flow<KoleksiWithVideos?> = videoDao.observeKoleksiById(koleksiId)
    fun observeKoleksiIdsForVideo(videoId: Long): Flow<List<Long>> = videoDao.observeKoleksiIdsForVideo(videoId)

    suspend fun getVideoById(id: Long): VideoWithProgress? = videoDao.getVideoById(id)
    suspend fun getSerialById(serialId: Long): SerialWithEpisodes? = videoDao.getSerialById(serialId)
    suspend fun getAllSerialEntities(): List<SerialEntity> = videoDao.getAllSerialEntities()

    fun hasMediaStorePermission(): Boolean = scanner.hasMediaStoreVideoPermission()

    suspend fun runV1MigrationAnalysisIfNeeded() {
        val current = settingsDataStore.settingsFlow.first()
        if (!current.v1MigrationAnalyzed) {
            scanner.analyzeExistingVideosForV11()
            settingsDataStore.markV1MigrationAnalyzed()
        }
    }

    suspend fun importVideos(uris: List<Uri>): Int = scanner.importDocumentUris(uris)

    suspend fun addAndScanFolder(treeUri: Uri): Int {
        settingsDataStore.addScannedFolder(treeUri.toString())
        return scanner.scanSafFolder(treeUri)
    }

    suspend fun removeScannedFolder(uriString: String) {
        settingsDataStore.removeScannedFolder(uriString)
    }

    suspend fun rescanAll(): Int {
        runV1MigrationAnalysisIfNeeded()
        val currentSettings = settingsDataStore.settingsFlow.first()
        var totalAdded = 0
        for (folderUri in currentSettings.scannedFolderUris) {
            totalAdded += scanner.scanSafFolder(Uri.parse(folderUri))
        }
        if (currentSettings.autoScanMediaStore && scanner.hasMediaStoreVideoPermission()) {
            totalAdded += scanner.scanMediaStore()
        }
        scanner.refreshAvailability()
        return totalAdded
    }

    suspend fun scanMediaStoreNow(): Int {
        val added = scanner.scanMediaStore()
        scanner.refreshAvailability()
        return added
    }

    // ===== VIDEO MUTATIONS =====

    suspend fun renameVideo(videoId: Long, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isNotEmpty()) {
            videoDao.updateTitle(videoId, trimmed)
        }
    }

    suspend fun updatePoster(videoId: Long, sourceUri: Uri): Boolean {
        val current = videoDao.getVideoById(videoId)?.video ?: return false
        val newPath = scanner.copyPosterToInternal("poster", videoId, sourceUri, current.pathPoster)
        if (newPath != null) {
            videoDao.updatePosterPath(videoId, newPath)
            return true
        }
        return false
    }

    suspend fun removeCustomPoster(videoId: Long) {
        val current = videoDao.getVideoById(videoId)?.video ?: return
        current.pathPoster?.let { runCatching { File(it).delete() } }
        videoDao.updatePosterPath(videoId, null)
    }

    suspend fun removeFromLibrary(videoId: Long) {
        val current = videoDao.getVideoById(videoId)?.video
        current?.pathPoster?.let { runCatching { File(it).delete() } }
        videoDao.deleteVideoById(videoId)
        videoDao.deleteEmptySerials()
    }

    suspend fun toggleFavorite(videoId: Long, currentFavorite: Boolean) {
        videoDao.updateFavorite(videoId, !currentFavorite)
    }

    suspend fun toggleWatchlist(videoId: Long, currentInWatchlist: Boolean) {
        videoDao.updateWatchlist(videoId, !currentInWatchlist)
    }

    suspend fun updateVideoYearAndCountry(videoId: Long, year: Int?, country: String?) {
        val cleanCountry = country?.trim()?.takeIf { it.isNotEmpty() }
        videoDao.updateYearAndCountry(videoId, year, cleanCountry)
    }

    suspend fun convertVideoToFilm(videoId: Long) {
        videoDao.updateMediaKind(
            id = videoId,
            jenis = MediaJenis.FILM,
            serialId = null,
            musim = null,
            episode = null,
            manual = true
        )
        videoDao.deleteEmptySerials()
    }

    suspend fun assignVideoToSerial(
        videoId: Long,
        serialTitleOrExistingId: Pair<Long?, String>,
        season: Int,
        episode: Int
    ) {
        val targetSerialId = serialTitleOrExistingId.first
            ?: scanner.getOrCreateSerialId(serialTitleOrExistingId.second.ifBlank { "Serial" })
        videoDao.updateMediaKind(
            id = videoId,
            jenis = MediaJenis.SERIAL,
            serialId = targetSerialId,
            musim = season.coerceAtLeast(1),
            episode = episode.coerceAtLeast(1),
            manual = true
        )
        // Inherit serial's genres onto the episode
        val serialGenreIds = videoDao.getGenreIdsForSerial(targetSerialId)
        if (serialGenreIds.isNotEmpty()) {
            videoDao.insertVideoGenres(serialGenreIds.map { VideoGenreCrossRef(videoId, it) })
        }
        videoDao.deleteEmptySerials()
    }

    // ===== PROGRESS & HISTORY (F17: >= 90% = selesai; watchlist stays untouched!) =====

    suspend fun saveProgress(videoId: Long, positionMs: Long, durationMs: Long) {
        val safePos = positionMs.coerceAtLeast(0L)
        val finished = durationMs > 0L && safePos >= (durationMs * 0.90).toLong()
        videoDao.upsertProgress(
            ProgressEntity(
                videoId = videoId,
                posisiMs = if (finished) durationMs else safePos,
                terakhirDitonton = System.currentTimeMillis(),
                selesai = finished
            )
        )
    }

    suspend fun removeHistoryItem(videoId: Long) {
        videoDao.clearProgress(videoId)
    }

    suspend fun clearAllHistory() {
        videoDao.clearAllProgress()
    }

    suspend fun updateVideoMetadataFromPlayer(
        videoId: Long,
        durationMs: Long,
        width: Int,
        height: Int
    ) {
        val current = videoDao.getVideoById(videoId)?.video ?: return
        val newDuration = if (durationMs > 0L) durationMs else current.durasiMs
        val newWidth = if (width > 0) width else current.lebar
        val newHeight = if (height > 0) height else current.tinggi
        if (newDuration != current.durasiMs || newWidth != current.lebar || newHeight != current.tinggi) {
            videoDao.updateVideo(
                current.copy(
                    durasiMs = newDuration,
                    lebar = newWidth,
                    tinggi = newHeight
                )
            )
        }
    }

    // ===== SERIALS (F13) =====

    suspend fun getNextEpisodeInSerial(currentVideoId: Long): VideoWithProgress? {
        val current = videoDao.getVideoById(currentVideoId)?.video ?: return null
        val serialId = current.serialId ?: return null
        val episodes = videoDao.getEpisodesForSerial(serialId)
        val index = episodes.indexOfFirst { it.video.id == currentVideoId }
        if (index < 0 || index + 1 >= episodes.size) return null
        return episodes[index + 1]
    }

    suspend fun renameSerial(serialId: Long, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isNotEmpty()) {
            videoDao.updateSerialTitle(serialId, trimmed)
        }
    }

    suspend fun updateSerialPoster(serialId: Long, sourceUri: Uri): Boolean {
        val current = videoDao.getSerialById(serialId)?.serial ?: return false
        val newPath = scanner.copyPosterToInternal("serial", serialId, sourceUri, current.pathPoster)
        if (newPath != null) {
            videoDao.updateSerialPoster(serialId, newPath)
            return true
        }
        return false
    }

    suspend fun updateSerialYearAndCountry(serialId: Long, year: Int?, country: String?) {
        val cleanCountry = country?.trim()?.takeIf { it.isNotEmpty() }
        videoDao.updateSerialYearAndCountry(serialId, year, cleanCountry)
    }

    suspend fun setSerialGenres(serialId: Long, genreIds: Set<Long>) {
        videoDao.clearSerialGenres(serialId)
        if (genreIds.isNotEmpty()) {
            videoDao.insertSerialGenres(genreIds.map { SerialGenreCrossRef(serialId, it) })
        }
        // Episodes inherit series genres
        val episodes = videoDao.getEpisodesForSerial(serialId)
        for (ep in episodes) {
            videoDao.clearVideoGenres(ep.video.id)
            if (genreIds.isNotEmpty()) {
                videoDao.insertVideoGenres(genreIds.map { VideoGenreCrossRef(ep.video.id, it) })
            }
        }
    }

    suspend fun mergeSerials(sourceSerialId: Long, targetSerialId: Long) {
        if (sourceSerialId == targetSerialId) return
        videoDao.moveEpisodesToSerial(sourceSerialId, targetSerialId)
        val sourceGenres = videoDao.getGenreIdsForSerial(sourceSerialId)
        if (sourceGenres.isNotEmpty()) {
            videoDao.insertSerialGenres(sourceGenres.map { SerialGenreCrossRef(targetSerialId, it) })
        }
        videoDao.deleteSerialById(sourceSerialId)
    }

    suspend fun splitSerialToFilms(serialId: Long) {
        videoDao.detachEpisodesFromSerial(serialId)
        videoDao.deleteSerialById(serialId)
    }

    // ===== GENRES (F18) =====

    suspend fun createCustomGenre(name: String): Long? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        val existing = videoDao.findGenreByName(trimmed)
        if (existing != null) return existing.id
        val inserted = videoDao.insertGenre(GenreEntity(nama = trimmed, bawaan = false))
        return if (inserted > 0L) inserted else videoDao.findGenreByName(trimmed)?.id
    }

    suspend fun setVideoGenres(videoId: Long, genreIds: Set<Long>) {
        videoDao.clearVideoGenres(videoId)
        if (genreIds.isNotEmpty()) {
            videoDao.insertVideoGenres(genreIds.map { VideoGenreCrossRef(videoId, it) })
        }
    }

    suspend fun bulkAddGenresToVideos(videoIds: Set<Long>, genreIds: Set<Long>) {
        if (videoIds.isEmpty() || genreIds.isEmpty()) return
        val refs = buildList {
            for (vid in videoIds) {
                for (gid in genreIds) {
                    add(VideoGenreCrossRef(vid, gid))
                }
            }
        }
        videoDao.insertVideoGenres(refs)
    }

    suspend fun bulkAddGenresToSerials(serialIds: Set<Long>, genreIds: Set<Long>) {
        if (serialIds.isEmpty() || genreIds.isEmpty()) return
        for (sid in serialIds) {
            videoDao.insertSerialGenres(genreIds.map { SerialGenreCrossRef(sid, it) })
            val episodes = videoDao.getEpisodesForSerial(sid)
            val epRefs = buildList {
                for (ep in episodes) {
                    for (gid in genreIds) {
                        add(VideoGenreCrossRef(ep.video.id, gid))
                    }
                }
            }
            if (epRefs.isNotEmpty()) videoDao.insertVideoGenres(epRefs)
        }
    }

    // ===== KOLEKSI (F16) =====

    suspend fun createKoleksi(nama: String, initialVideoIds: List<Long> = emptyList()): Long? {
        val trimmed = nama.trim()
        if (trimmed.isEmpty()) return null
        val id = videoDao.insertKoleksi(KoleksiEntity(nama = trimmed))
        if (initialVideoIds.isNotEmpty()) {
            val refs = initialVideoIds.mapIndexed { idx, vid ->
                KoleksiVideoCrossRef(koleksiId = id, videoId = vid, urutan = idx)
            }
            videoDao.insertKoleksiVideos(refs)
        }
        return id
    }

    suspend fun renameKoleksi(koleksiId: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            videoDao.renameKoleksi(koleksiId, trimmed)
        }
    }

    suspend fun deleteKoleksi(koleksiId: Long) {
        // CASCADE only removes rows in koleksi_video; videos themselves remain intact!
        videoDao.deleteKoleksi(koleksiId)
    }

    suspend fun addVideosToKoleksi(koleksiId: Long, videoIds: Collection<Long>) {
        if (videoIds.isEmpty()) return
        val startOrder = videoDao.getMaxKoleksiOrder(koleksiId) + 1
        val refs = videoIds.mapIndexed { idx, vid ->
            KoleksiVideoCrossRef(koleksiId = koleksiId, videoId = vid, urutan = startOrder + idx)
        }
        videoDao.insertKoleksiVideos(refs)
    }

    suspend fun removeVideoFromKoleksi(koleksiId: Long, videoId: Long) {
        videoDao.removeVideoFromKoleksi(koleksiId, videoId)
    }

    suspend fun toggleVideoInKoleksi(koleksiId: Long, videoId: Long, currentlyIn: Boolean) {
        if (currentlyIn) {
            videoDao.removeVideoFromKoleksi(koleksiId, videoId)
        } else {
            addVideosToKoleksi(koleksiId, listOf(videoId))
        }
    }

    // ===== SUBTITLES & SETTINGS =====

    suspend fun findMatchingSubtitles(video: VideoEntity): List<ExternalSubtitleFile> =
        scanner.findMatchingSubtitles(video)

    suspend fun prepareSubtitleUri(uri: Uri, mimeType: String, delayMs: Long): Uri =
        scanner.prepareSubtitleUri(uri, mimeType, delayMs)

    fun detectSubtitleMimeType(fileName: String): String = scanner.detectSubtitleMimeType(fileName)
    fun getDisplayName(uri: Uri): String = scanner.getDisplayName(uri)

    suspend fun setAutoScanMediaStore(enabled: Boolean) = settingsDataStore.setAutoScanMediaStore(enabled)
    suspend fun setSeekStepSeconds(seconds: Int) = settingsDataStore.setSeekStepSeconds(seconds)
    suspend fun setDefaultSpeed(speed: Float) = settingsDataStore.setDefaultSpeed(speed)
    suspend fun setSubtitleTextSizeSp(sizeSp: Float) = settingsDataStore.setSubtitleTextSizeSp(sizeSp)
    suspend fun setSubtitleStyle(style: SubtitleStyle) = settingsDataStore.setSubtitleStyle(style)
    suspend fun setSubtitleDelayMs(delayMs: Long) = settingsDataStore.setSubtitleDelayMs(delayMs)
    suspend fun setAppLanguage(language: AppLanguage) = settingsDataStore.setAppLanguage(language)

    suspend fun addRecentSearch(query: String) = settingsDataStore.addRecentSearch(query)
    suspend fun removeRecentSearch(query: String) = settingsDataStore.removeRecentSearch(query)
    suspend fun clearRecentSearches() = settingsDataStore.clearRecentSearches()
}
