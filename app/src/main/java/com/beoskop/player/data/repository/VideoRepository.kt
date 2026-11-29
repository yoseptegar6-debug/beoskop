package com.beoskop.player.data.repository

import android.net.Uri
import com.beoskop.player.data.datastore.AppSettings
import com.beoskop.player.data.datastore.SettingsDataStore
import com.beoskop.player.data.db.DownloadStatus
import com.beoskop.player.data.db.GenreEntity
import com.beoskop.player.data.db.KoleksiEntity
import com.beoskop.player.data.db.KoleksiVideoCrossRef
import com.beoskop.player.data.db.KoleksiWithVideos
import com.beoskop.player.data.db.MediaJenis
import com.beoskop.player.data.db.MediaSumber
import com.beoskop.player.data.db.ProgressEntity
import com.beoskop.player.data.db.SerialEntity
import com.beoskop.player.data.db.SerialGenreCrossRef
import com.beoskop.player.data.db.SerialWithEpisodes
import com.beoskop.player.data.db.VideoDao
import com.beoskop.player.data.db.VideoEntity
import com.beoskop.player.data.db.VideoGenreCrossRef
import com.beoskop.player.data.db.VideoWithProgress
import com.beoskop.player.data.drive.DriveApiClient
import com.beoskop.player.data.drive.DriveAuthManager
import com.beoskop.player.data.drive.DriveDownloadManager
import com.beoskop.player.data.drive.DriveFolderLookupResult
import com.beoskop.player.data.drive.DriveImageCandidate
import com.beoskop.player.data.drive.DriveItem
import com.beoskop.player.data.drive.DriveListResult
import com.beoskop.player.data.drive.DrivePosterMatcher
import com.beoskop.player.data.model.SubtitleStyle
import com.beoskop.player.data.scanner.ExternalSubtitleFile
import com.beoskop.player.data.scanner.VideoScanner
import com.beoskop.player.data.security.SecureKeyStore
import com.beoskop.player.data.tmdb.TmdbClient
import com.beoskop.player.data.tmdb.TmdbDetailResult
import com.beoskop.player.data.tmdb.TmdbMatchOutcome
import com.beoskop.player.data.tmdb.TmdbMatcher
import com.beoskop.player.util.AppLanguage
import com.beoskop.player.util.DetectedMediaKind
import com.beoskop.player.util.ManualEditFlags
import com.beoskop.player.util.MediaFilenameParser
import com.beoskop.player.util.NetworkMonitor
import com.beoskop.player.util.NetworkStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class BulkTmdbSummary(
    val updated: Int,
    val skipped: Int,
    val total: Int
)

@Singleton
class VideoRepository @Inject constructor(
    private val videoDao: VideoDao,
    private val scanner: VideoScanner,
    private val settingsDataStore: SettingsDataStore,
    private val tmdbClient: TmdbClient,
    private val secureKeyStore: SecureKeyStore,
    private val driveAuthManager: DriveAuthManager,
    private val driveApiClient: DriveApiClient,
    private val driveDownloadManager: DriveDownloadManager,
    private val networkMonitor: NetworkMonitor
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
    val networkStatus: Flow<NetworkStatus> = networkMonitor.statusFlow

    private val autoEnrichScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun currentNetworkStatus(): NetworkStatus = networkMonitor.currentStatus()
    fun observeVideoById(id: Long): Flow<VideoWithProgress?> = videoDao.observeVideoById(id)
    fun observeSerialById(serialId: Long): Flow<SerialWithEpisodes?> = videoDao.observeSerialById(serialId)
    fun observeKoleksiById(koleksiId: Long): Flow<KoleksiWithVideos?> = videoDao.observeKoleksiById(koleksiId)
    fun observeKoleksiIdsForVideo(videoId: Long): Flow<List<Long>> = videoDao.observeKoleksiIdsForVideo(videoId)

    suspend fun getVideoById(id: Long): VideoWithProgress? = videoDao.getVideoById(id)
    suspend fun getSerialById(serialId: Long): SerialWithEpisodes? = videoDao.getSerialById(serialId)
    fun hasMediaStorePermission(): Boolean = scanner.hasMediaStoreVideoPermission()

    // ===== LOCAL SCANNING =====

    suspend fun runV1MigrationAnalysisIfNeeded() {
        val current = settingsDataStore.settingsFlow.first()
        if (!current.v1MigrationAnalyzed) {
            scanner.analyzeExistingVideosForV11()
            settingsDataStore.markV1MigrationAnalyzed()
        }
    }

    suspend fun importVideos(uris: List<Uri>): Int {
        val added = scanner.importDocumentUris(uris)
        if (added > 0) triggerAutoEnrichMissingInBackground()
        return added
    }

    suspend fun addAndScanFolder(treeUri: Uri): Int {
        settingsDataStore.addScannedFolder(treeUri.toString())
        val added = scanner.scanSafFolder(treeUri)
        if (added > 0) triggerAutoEnrichMissingInBackground()
        return added
    }

    suspend fun removeScannedFolder(uriString: String) = settingsDataStore.removeScannedFolder(uriString)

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
        if (totalAdded > 0) triggerAutoEnrichMissingInBackground()
        return totalAdded
    }

    suspend fun scanMediaStoreNow(): Int {
        val added = scanner.scanMediaStore()
        scanner.refreshAvailability()
        if (added > 0) triggerAutoEnrichMissingInBackground()
        return added
    }

    // ===== GOOGLE DRIVE (F20–F25) =====

    suspend fun listDriveFolder(folderId: String = "root"): DriveListResult =
        driveApiClient.listFolder(folderId)

    suspend fun listDriveSharedWithMe(): DriveListResult =
        driveApiClient.listSharedWithMe()

    suspend fun findBeoskopDriveFolder(): DriveFolderLookupResult =
        driveApiClient.findBeoskopFolder("BEOSKOP")

    suspend fun importDriveVideos(items: List<DriveItem>): Int {
        var added = 0
        val newlyInserted = mutableListOf<Pair<Long, String?>>()
        for (rawItem in items) {
            if (rawItem.isFolder) continue
            val item = if (rawItem.isShortcut) {
                driveApiClient.getFileMetadata(rawItem.id).getOrNull() ?: rawItem
            } else {
                rawItem
            }
            if (item.isFolder) continue
            val existing = videoDao.getVideoByDriveFileId(item.id)
            if (existing != null) continue

            val parsed = MediaFilenameParser.parse(item.name)
            val serialId = if (parsed.kind == DetectedMediaKind.SERIAL && !parsed.seriesTitle.isNullOrBlank()) {
                scanner.getOrCreateSerialId(parsed.seriesTitle, parsed.year)
            } else null

            val entity = VideoEntity(
                uri = "gdrive://${item.id}",
                judul = parsed.displayTitle,
                namaFile = item.name,
                durasiMs = item.durationMs,
                lebar = item.width,
                tinggi = item.height,
                ukuranByte = item.sizeBytes,
                tanggalDitambah = System.currentTimeMillis(),
                fileTersedia = true,
                jenis = if (serialId != null) MediaJenis.SERIAL else MediaJenis.FILM,
                serialId = serialId,
                musim = parsed.season,
                episode = parsed.episode,
                tahun = parsed.year,
                sumber = MediaSumber.DRIVE,
                driveFileId = item.id,
                driveFolderId = item.parentFolderId,
                statusUnduh = if (item.canDownload) DownloadStatus.NONE else DownloadStatus.RESTRICTED
            )
            val insertedId = videoDao.insertVideo(entity)
            if (insertedId > 0L) {
                added++
                newlyInserted.add(insertedId to item.thumbnailLink)
            }
        }
        if (newlyInserted.isNotEmpty()) {
            autoEnrichScope.launch {
                val folderImagesCache = mutableMapOf<String, List<DriveImageCandidate>>()
                for ((videoId, thumbLink) in newlyInserted) {
                    runCatching {
                        enrichSingleVideoArtwork(
                            videoId = videoId,
                            driveThumbnailLink = thumbLink,
                            folderImagesCache = folderImagesCache
                        )
                    }
                }
            }
        }
        return added
    }

    suspend fun setDriveConnectedEmail(email: String) = settingsDataStore.setDriveAccountEmail(email)

    suspend fun disconnectDrive() {
        driveAuthManager.revokeAndSignOut()
        settingsDataStore.setDriveAccountEmail(null)
    }

    suspend fun startDriveDownload(videoId: Long, allowCellularOverride: Boolean = false) {
        val currentSettings = settingsDataStore.settingsFlow.first()
        val wifiOnly = if (allowCellularOverride) false else currentSettings.downloadWifiOnly
        driveDownloadManager.enqueueDownload(videoId, wifiOnly = wifiOnly)
    }

    suspend fun pauseDriveDownload(videoId: Long) = driveDownloadManager.pauseDownload(videoId)

    suspend fun cancelDriveDownload(videoId: Long) = driveDownloadManager.cancelDownload(videoId)

    suspend fun deleteLocalDriveDownload(videoId: Long) {
        val video = videoDao.getVideoById(videoId)?.video ?: return
        driveDownloadManager.deleteLocalDownload(video)
    }

    // ===== TMDB AUTO-FILL (F26–F27) =====

    fun hasTmdbApiKey(): Boolean = tmdbClient.hasApiKey()
    fun getTmdbApiKey(): String = secureKeyStore.getTmdbApiKey()
    fun saveTmdbApiKey(apiKey: String) = secureKeyStore.saveTmdbApiKey(apiKey)

    suspend fun searchTmdbForVideo(
        videoId: Long,
        overrideQuery: String? = null,
        overrideYear: Int? = null
    ): TmdbMatchOutcome {
        val item = videoDao.getVideoById(videoId) ?: return TmdbMatchOutcome.NotFound
        val v = item.video
        val isTv = v.jenis == MediaJenis.SERIAL
        val parsed = MediaFilenameParser.parse(v.namaFile)
        val query = (overrideQuery?.takeIf { it.isNotBlank() }
            ?: if (isTv) parsed.seriesTitle ?: v.judul else v.judul)
        val year = overrideYear ?: v.tahun ?: parsed.year
        val lang = settingsDataStore.settingsFlow.first().tmdbLanguage
        val candidates = tmdbClient.searchCandidates(query, year, isTv, lang)
        return TmdbMatcher.evaluateCandidates(query, year, candidates)
    }

    suspend fun applyTmdbMatchToVideo(videoId: Long, tmdbId: Int, isTv: Boolean): Boolean {
        val item = videoDao.getVideoById(videoId) ?: return false
        val lang = settingsDataStore.settingsFlow.first().tmdbLanguage
        val detail = tmdbClient.fetchDetails(tmdbId, isTv, lang) ?: return false
        return applyTmdbDetailToVideo(item, detail)
    }

    private suspend fun applyTmdbDetailToVideo(item: VideoWithProgress, detail: TmdbDetailResult): Boolean {
        val v = item.video
        val flags = v.dieditManual

        val finalYear = if (!ManualEditFlags.has(flags, ManualEditFlags.TAHUN) && v.tahun == null) {
            detail.year
        } else v.tahun

        val finalCountry = if (!ManualEditFlags.has(flags, ManualEditFlags.NEGARA) && v.negara.isNullOrBlank()) {
            detail.country
        } else v.negara

        val finalSynopsis = if (!ManualEditFlags.has(flags, ManualEditFlags.SINOPSIS) && v.sinopsis.isNullOrBlank()) {
            detail.synopsis
        } else v.sinopsis

        val finalPoster = if (!ManualEditFlags.has(flags, ManualEditFlags.POSTER) && v.pathPoster.isNullOrBlank() && !detail.posterUrl.isNullOrBlank()) {
            tmdbClient.downloadPosterLocally("poster", v.id, detail.posterUrl, v.pathPoster) ?: v.pathPoster
        } else v.pathPoster

        videoDao.updateVideoTmdbFields(
            id = v.id,
            tmdbId = detail.tmdbId,
            synopsis = finalSynopsis,
            rating = detail.rating ?: v.rating,
            year = finalYear,
            country = finalCountry,
            posterPath = finalPoster
        )

        // Genres: only fill if not manually edited AND currently has no genres
        if (!ManualEditFlags.has(flags, ManualEditFlags.GENRE) && item.genres.isEmpty() && detail.genres.isNotEmpty()) {
            val genreIds = detail.genres.mapNotNull { createCustomGenre(it) }
            if (genreIds.isNotEmpty()) {
                videoDao.insertVideoGenres(genreIds.map { VideoGenreCrossRef(v.id, it) })
            }
        }
        return true
    }

    suspend fun searchTmdbForSerial(serialId: Long, overrideQuery: String? = null): TmdbMatchOutcome {
        val serial = videoDao.getSerialById(serialId) ?: return TmdbMatchOutcome.NotFound
        val query = overrideQuery?.takeIf { it.isNotBlank() } ?: serial.serial.judul
        val year = serial.resolvedYear
        val lang = settingsDataStore.settingsFlow.first().tmdbLanguage
        val candidates = tmdbClient.searchCandidates(query, year, isTv = true, language = lang)
        return TmdbMatcher.evaluateCandidates(query, year, candidates)
    }

    suspend fun applyTmdbMatchToSerial(serialId: Long, tmdbId: Int): Boolean {
        val serialItem = videoDao.getSerialById(serialId) ?: return false
        val s = serialItem.serial
        val lang = settingsDataStore.settingsFlow.first().tmdbLanguage
        val detail = tmdbClient.fetchDetails(tmdbId, isTv = true, language = lang) ?: return false

        val flags = s.dieditManual
        val finalYear = if (!ManualEditFlags.has(flags, ManualEditFlags.TAHUN) && s.tahun == null) detail.year else s.tahun
        val finalCountry = if (!ManualEditFlags.has(flags, ManualEditFlags.NEGARA) && s.negara.isNullOrBlank()) detail.country else s.negara
        val finalSynopsis = if (!ManualEditFlags.has(flags, ManualEditFlags.SINOPSIS) && s.sinopsis.isNullOrBlank()) detail.synopsis else s.sinopsis
        val finalPoster = if (!ManualEditFlags.has(flags, ManualEditFlags.POSTER) && s.pathPoster.isNullOrBlank() && !detail.posterUrl.isNullOrBlank()) {
            tmdbClient.downloadPosterLocally("serial", s.id, detail.posterUrl, s.pathPoster) ?: s.pathPoster
        } else s.pathPoster

        videoDao.updateSerialTmdbFields(
            serialId = s.id,
            tmdbId = detail.tmdbId,
            synopsis = finalSynopsis,
            rating = detail.rating ?: s.rating,
            year = finalYear,
            country = finalCountry,
            posterPath = finalPoster
        )

        if (!ManualEditFlags.has(flags, ManualEditFlags.GENRE) && serialItem.genres.isEmpty() && detail.genres.isNotEmpty()) {
            val genreIds = detail.genres.mapNotNull { createCustomGenre(it) }.toSet()
            if (genreIds.isNotEmpty()) {
                setSerialGenres(s.id, genreIds, markManual = false)
            }
        }
        return true
    }

    suspend fun bulkAutoFillTmdb(
        videos: List<VideoWithProgress>,
        onProgress: (current: Int, total: Int) -> Unit
    ): BulkTmdbSummary {
        var updated = 0
        var skipped = 0
        val total = videos.size
        val folderImagesCache = mutableMapOf<String, List<DriveImageCandidate>>()

        videos.forEachIndexed { index, item ->
            onProgress(index + 1, total)
            val didUpdate = runCatching {
                enrichSingleVideoArtwork(
                    videoId = item.video.id,
                    driveThumbnailLink = null,
                    folderImagesCache = folderImagesCache
                )
            }.getOrDefault(false)
            if (didUpdate) updated++ else skipped++
        }
        return BulkTmdbSummary(updated = updated, skipped = skipped, total = total)
    }

    private fun triggerAutoEnrichMissingInBackground() {
        if (!tmdbClient.hasApiKey() || !networkMonitor.currentStatus().isOnline) return
        autoEnrichScope.launch {
            val all = runCatching { videoDao.getAllVideoEntities() }.getOrDefault(emptyList())
            val targets = all.filter {
                it.pathPoster.isNullOrBlank() &&
                    it.tmdbId == null &&
                    !ManualEditFlags.has(it.dieditManual, ManualEditFlags.POSTER)
            }
            val folderImagesCache = mutableMapOf<String, List<DriveImageCandidate>>()
            for (video in targets) {
                runCatching {
                    enrichSingleVideoArtwork(
                        videoId = video.id,
                        driveThumbnailLink = null,
                        folderImagesCache = folderImagesCache
                    )
                }
            }
        }
    }

    /**
     * 3-layer automatic artwork & metadata pipeline:
     * Layer 1: Custom image (.jpg/.png/.webp) alongside video in the same Google Drive folder.
     * Layer 2: TMDB auto-fill (poster if still empty + synopsis, rating, genres, year, country).
     * Layer 3: Google Drive auto-generated video thumbnail fallback when not on TMDB.
     */
    private suspend fun enrichSingleVideoArtwork(
        videoId: Long,
        driveThumbnailLink: String?,
        folderImagesCache: MutableMap<String, List<DriveImageCandidate>>
    ): Boolean {
        val initial = videoDao.getVideoById(videoId) ?: return false
        val v = initial.video
        var updatedAnything = false

        // Layer 1: Custom poster image stored in the same Google Drive folder
        if (v.isDrive &&
            v.pathPoster.isNullOrBlank() &&
            !ManualEditFlags.has(v.dieditManual, ManualEditFlags.POSTER) &&
            !v.driveFolderId.isNullOrBlank()
        ) {
            val images = folderImagesCache.getOrPut(v.driveFolderId) {
                driveApiClient.listImagesInFolder(v.driveFolderId)
            }
            val serialTitle = v.serialId?.let { videoDao.getSerialById(it)?.serial?.judul }
            val matchedImage = DrivePosterMatcher.findMatchingImage(
                videoFileName = v.namaFile,
                imagesInSameFolder = images,
                serialTitle = serialTitle
            )
            if (matchedImage != null) {
                val posterPath = driveApiClient.downloadDrivePoster(
                    imageFileId = matchedImage.id,
                    imageFileName = matchedImage.name,
                    prefix = "poster",
                    entityId = v.id
                )
                if (posterPath != null) {
                    videoDao.updatePosterPath(v.id, posterPath)
                    updatedAnything = true
                    if (v.serialId != null) {
                        val serial = videoDao.getSerialById(v.serialId)?.serial
                        if (serial != null &&
                            serial.pathPoster.isNullOrBlank() &&
                            !ManualEditFlags.has(serial.dieditManual, ManualEditFlags.POSTER)
                        ) {
                            videoDao.updateSerialPoster(serial.id, posterPath)
                        }
                    }
                }
            }
        }

        // Layer 2: TMDB metadata & poster (never overwrites Layer 1 poster or manual edits)
        val afterLayer1 = videoDao.getVideoById(videoId) ?: return updatedAnything
        val lv = afterLayer1.video
        if (tmdbClient.hasApiKey() && (lv.tmdbId == null || lv.pathPoster.isNullOrBlank())) {
            val isTv = lv.jenis == MediaJenis.SERIAL
            val parsed = MediaFilenameParser.parse(lv.namaFile)
            val query = if (isTv) parsed.seriesTitle ?: lv.judul else lv.judul
            val year = lv.tahun ?: parsed.year
            val lang = settingsDataStore.settingsFlow.first().tmdbLanguage
            val candidates = tmdbClient.searchCandidates(query, year, isTv, lang)
            when (val outcome = TmdbMatcher.evaluateCandidates(query, year, candidates)) {
                is TmdbMatchOutcome.ExactMatch -> {
                    val detail = tmdbClient.fetchDetails(outcome.candidate.tmdbId, isTv, lang)
                    if (detail != null && applyTmdbDetailToVideo(afterLayer1, detail)) {
                        updatedAnything = true
                        if (isTv && lv.serialId != null) {
                            val serial = videoDao.getSerialById(lv.serialId)?.serial
                            if (serial != null && (serial.pathPoster.isNullOrBlank() || serial.tmdbId == null)) {
                                applyTmdbMatchToSerial(lv.serialId, detail.tmdbId)
                            }
                        }
                    }
                }
                else -> Unit
            }
        }

        // Layer 3: Google Drive auto-generated video thumbnail fallback
        val afterLayer2 = videoDao.getVideoById(videoId)?.video ?: return updatedAnything
        if (afterLayer2.isDrive &&
            afterLayer2.pathPoster.isNullOrBlank() &&
            afterLayer2.pathThumbnail.isNullOrBlank()
        ) {
            val thumbUrl = driveThumbnailLink?.takeIf { it.isNotBlank() }
                ?: afterLayer2.driveFileId?.let { driveApiClient.getFileMetadata(it).getOrNull()?.thumbnailLink }
            if (!thumbUrl.isNullOrBlank()) {
                val localThumb = driveApiClient.downloadDriveThumbnail(thumbUrl, afterLayer2.id)
                if (localThumb != null) {
                    videoDao.updateThumbnailPath(afterLayer2.id, localThumb)
                    updatedAnything = true
                }
            }
        }

        return updatedAnything
    }

    // ===== VIDEO MUTATIONS (with Manual Edit Protection!) =====

    suspend fun renameVideo(videoId: Long, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isNotEmpty()) videoDao.updateTitle(videoId, trimmed)
    }

    suspend fun updatePoster(videoId: Long, sourceUri: Uri): Boolean {
        val current = videoDao.getVideoById(videoId)?.video ?: return false
        val newPath = scanner.copyPosterToInternal("poster", videoId, sourceUri, current.pathPoster)
        if (newPath != null) {
            videoDao.updatePosterPath(videoId, newPath)
            videoDao.updateManualEditFlags(videoId, ManualEditFlags.add(current.dieditManual, ManualEditFlags.POSTER))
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
        if (current != null && current.isDrive) {
            driveDownloadManager.cancelDownload(videoId)
        }
        current?.pathPoster?.let { runCatching { File(it).delete() } }
        videoDao.deleteVideoById(videoId)
        videoDao.deleteEmptySerials()
    }

    suspend fun toggleFavorite(videoId: Long, currentFavorite: Boolean) =
        videoDao.updateFavorite(videoId, !currentFavorite)

    suspend fun toggleWatchlist(videoId: Long, currentInWatchlist: Boolean) =
        videoDao.updateWatchlist(videoId, !currentInWatchlist)

    suspend fun updateVideoYearAndCountry(videoId: Long, year: Int?, country: String?) {
        val current = videoDao.getVideoById(videoId)?.video ?: return
        val cleanCountry = country?.trim()?.takeIf { it.isNotEmpty() }
        videoDao.updateYearAndCountry(videoId, year, cleanCountry)
        var flags = current.dieditManual
        if (year != current.tahun) flags = ManualEditFlags.add(flags, ManualEditFlags.TAHUN)
        if (cleanCountry != current.negara) flags = ManualEditFlags.add(flags, ManualEditFlags.NEGARA)
        if (flags != current.dieditManual) videoDao.updateManualEditFlags(videoId, flags)
    }

    suspend fun convertVideoToFilm(videoId: Long) {
        videoDao.updateMediaKind(videoId, MediaJenis.FILM, null, null, null, manual = true)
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
        val serialGenreIds = videoDao.getGenreIdsForSerial(targetSerialId)
        if (serialGenreIds.isNotEmpty()) {
            videoDao.insertVideoGenres(serialGenreIds.map { VideoGenreCrossRef(videoId, it) })
        }
        videoDao.deleteEmptySerials()
    }

    // ===== PROGRESS & HISTORY =====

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

    suspend fun removeHistoryItem(videoId: Long) = videoDao.clearProgress(videoId)
    suspend fun clearAllHistory() = videoDao.clearAllProgress()

    suspend fun updateVideoMetadataFromPlayer(videoId: Long, durationMs: Long, width: Int, height: Int) {
        val current = videoDao.getVideoById(videoId)?.video ?: return
        val newDuration = if (durationMs > 0L) durationMs else current.durasiMs
        val newWidth = if (width > 0) width else current.lebar
        val newHeight = if (height > 0) height else current.tinggi
        if (newDuration != current.durasiMs || newWidth != current.lebar || newHeight != current.tinggi) {
            videoDao.updateVideo(current.copy(durasiMs = newDuration, lebar = newWidth, tinggi = newHeight))
        }
    }

    // ===== SERIALS =====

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
        if (trimmed.isNotEmpty()) videoDao.updateSerialTitle(serialId, trimmed)
    }

    suspend fun updateSerialPoster(serialId: Long, sourceUri: Uri): Boolean {
        val current = videoDao.getSerialById(serialId)?.serial ?: return false
        val newPath = scanner.copyPosterToInternal("serial", serialId, sourceUri, current.pathPoster)
        if (newPath != null) {
            videoDao.updateSerialPoster(serialId, newPath)
            videoDao.updateSerialManualEditFlags(serialId, ManualEditFlags.add(current.dieditManual, ManualEditFlags.POSTER))
            return true
        }
        return false
    }

    suspend fun updateSerialYearAndCountry(serialId: Long, year: Int?, country: String?) {
        val current = videoDao.getSerialById(serialId)?.serial ?: return
        val cleanCountry = country?.trim()?.takeIf { it.isNotEmpty() }
        videoDao.updateSerialYearAndCountry(serialId, year, cleanCountry)
        var flags = current.dieditManual
        if (year != current.tahun) flags = ManualEditFlags.add(flags, ManualEditFlags.TAHUN)
        if (cleanCountry != current.negara) flags = ManualEditFlags.add(flags, ManualEditFlags.NEGARA)
        if (flags != current.dieditManual) videoDao.updateSerialManualEditFlags(serialId, flags)
    }

    suspend fun setSerialGenres(serialId: Long, genreIds: Set<Long>, markManual: Boolean = true) {
        videoDao.clearSerialGenres(serialId)
        if (genreIds.isNotEmpty()) {
            videoDao.insertSerialGenres(genreIds.map { SerialGenreCrossRef(serialId, it) })
        }
        if (markManual) {
            val current = videoDao.getSerialById(serialId)?.serial
            if (current != null) {
                videoDao.updateSerialManualEditFlags(serialId, ManualEditFlags.add(current.dieditManual, ManualEditFlags.GENRE))
            }
        }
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

    // ===== GENRES =====

    suspend fun createCustomGenre(name: String): Long? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        val existing = videoDao.findGenreByName(trimmed)
        if (existing != null) return existing.id
        val inserted = videoDao.insertGenre(GenreEntity(nama = trimmed, bawaan = false))
        return if (inserted > 0L) inserted else videoDao.findGenreByName(trimmed)?.id
    }

    suspend fun setVideoGenres(videoId: Long, genreIds: Set<Long>) {
        val current = videoDao.getVideoById(videoId)?.video
        videoDao.clearVideoGenres(videoId)
        if (genreIds.isNotEmpty()) {
            videoDao.insertVideoGenres(genreIds.map { VideoGenreCrossRef(videoId, it) })
        }
        if (current != null) {
            videoDao.updateManualEditFlags(videoId, ManualEditFlags.add(current.dieditManual, ManualEditFlags.GENRE))
        }
    }

    suspend fun bulkAddGenresToVideos(videoIds: Set<Long>, genreIds: Set<Long>) {
        if (videoIds.isEmpty() || genreIds.isEmpty()) return
        val refs = buildList {
            for (vid in videoIds) {
                for (gid in genreIds) add(VideoGenreCrossRef(vid, gid))
            }
        }
        videoDao.insertVideoGenres(refs)
        for (vid in videoIds) {
            val current = videoDao.getVideoById(vid)?.video ?: continue
            videoDao.updateManualEditFlags(vid, ManualEditFlags.add(current.dieditManual, ManualEditFlags.GENRE))
        }
    }

    suspend fun bulkAddGenresToSerials(serialIds: Set<Long>, genreIds: Set<Long>) {
        if (serialIds.isEmpty() || genreIds.isEmpty()) return
        for (sid in serialIds) {
            videoDao.insertSerialGenres(genreIds.map { SerialGenreCrossRef(sid, it) })
            val currentSerial = videoDao.getSerialById(sid)?.serial
            if (currentSerial != null) {
                videoDao.updateSerialManualEditFlags(sid, ManualEditFlags.add(currentSerial.dieditManual, ManualEditFlags.GENRE))
            }
            val episodes = videoDao.getEpisodesForSerial(sid)
            val epRefs = buildList {
                for (ep in episodes) {
                    for (gid in genreIds) add(VideoGenreCrossRef(ep.video.id, gid))
                }
            }
            if (epRefs.isNotEmpty()) videoDao.insertVideoGenres(epRefs)
        }
    }

    // ===== KOLEKSI =====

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
        if (trimmed.isNotEmpty()) videoDao.renameKoleksi(koleksiId, trimmed)
    }

    suspend fun deleteKoleksi(koleksiId: Long) = videoDao.deleteKoleksi(koleksiId)

    suspend fun addVideosToKoleksi(koleksiId: Long, videoIds: Collection<Long>) {
        if (videoIds.isEmpty()) return
        val startOrder = videoDao.getMaxKoleksiOrder(koleksiId) + 1
        val refs = videoIds.mapIndexed { idx, vid ->
            KoleksiVideoCrossRef(koleksiId = koleksiId, videoId = vid, urutan = startOrder + idx)
        }
        videoDao.insertKoleksiVideos(refs)
    }

    suspend fun removeVideoFromKoleksi(koleksiId: Long, videoId: Long) =
        videoDao.removeVideoFromKoleksi(koleksiId, videoId)

    suspend fun toggleVideoInKoleksi(koleksiId: Long, videoId: Long, currentlyIn: Boolean) {
        if (currentlyIn) videoDao.removeVideoFromKoleksi(koleksiId, videoId)
        else addVideosToKoleksi(koleksiId, listOf(videoId))
    }

    // ===== SUBTITLES & SETTINGS =====

    suspend fun findMatchingSubtitles(video: VideoEntity): List<ExternalSubtitleFile> {
        return if (video.isDrive) {
            driveApiClient.fetchStrictMatchingSubtitles(video.driveFolderId, video.namaFile)
        } else {
            scanner.findMatchingSubtitles(video)
        }
    }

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
    suspend fun setDownloadWifiOnly(wifiOnly: Boolean) = settingsDataStore.setDownloadWifiOnly(wifiOnly)
    suspend fun setTmdbLanguage(lang: String) = settingsDataStore.setTmdbLanguage(lang)

    suspend fun addRecentSearch(query: String) = settingsDataStore.addRecentSearch(query)
    suspend fun removeRecentSearch(query: String) = settingsDataStore.removeRecentSearch(query)
    suspend fun clearRecentSearches() = settingsDataStore.clearRecentSearches()
}
