package com.beoskop.player.data.repository

import android.net.Uri
import com.beoskop.player.data.datastore.AppSettings
import com.beoskop.player.data.datastore.SettingsDataStore
import com.beoskop.player.data.db.ProgressEntity
import com.beoskop.player.data.db.VideoDao
import com.beoskop.player.data.db.VideoEntity
import com.beoskop.player.data.db.VideoWithProgress
import com.beoskop.player.data.model.SubtitleStyle
import com.beoskop.player.data.scanner.ExternalSubtitleFile
import com.beoskop.player.data.scanner.VideoScanner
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
    val continueWatching: Flow<List<VideoWithProgress>> = videoDao.observeContinueWatching()
    val heroVideo: Flow<VideoWithProgress?> = videoDao.observeHeroVideo()
    val settings: Flow<AppSettings> = settingsDataStore.settingsFlow

    fun observeVideoById(id: Long): Flow<VideoWithProgress?> = videoDao.observeVideoById(id)

    suspend fun getVideoById(id: Long): VideoWithProgress? = videoDao.getVideoById(id)

    fun hasMediaStorePermission(): Boolean = scanner.hasMediaStoreVideoPermission()

    suspend fun importVideos(uris: List<Uri>): Int = scanner.importDocumentUris(uris)

    suspend fun addAndScanFolder(treeUri: Uri): Int {
        settingsDataStore.addScannedFolder(treeUri.toString())
        return scanner.scanSafFolder(treeUri)
    }

    suspend fun removeScannedFolder(uriString: String) {
        settingsDataStore.removeScannedFolder(uriString)
    }

    suspend fun rescanAll(): Int {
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

    suspend fun renameVideo(videoId: Long, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isNotEmpty()) {
            videoDao.updateTitle(videoId, trimmed)
        }
    }

    suspend fun updatePoster(videoId: Long, sourceUri: Uri): Boolean {
        val current = videoDao.getVideoById(videoId)?.video ?: return false
        val newPath = scanner.copyPosterToInternal(videoId, sourceUri, current.pathPoster)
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
    }

    suspend fun saveProgress(videoId: Long, positionMs: Long, durationMs: Long) {
        val safePos = positionMs.coerceAtLeast(0L)
        val finished = durationMs > 0L && safePos >= (durationMs * 0.95).toLong()
        videoDao.upsertProgress(
            ProgressEntity(
                videoId = videoId,
                posisiMs = if (finished) 0L else safePos,
                terakhirDitonton = System.currentTimeMillis(),
                selesai = finished
            )
        )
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
}
