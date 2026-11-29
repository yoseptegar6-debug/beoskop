package com.beoskop.player.data.drive

import android.content.Context
import android.net.Uri
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.beoskop.player.data.db.DownloadStatus
import com.beoskop.player.data.db.VideoDao
import com.beoskop.player.data.db.VideoEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DriveDownloadManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val videoDao: VideoDao
) {
    private val workManager = WorkManager.getInstance(context)

    private fun workName(videoId: Long) = "beoskop_drive_dl_$videoId"

    suspend fun enqueueDownload(videoId: Long, wifiOnly: Boolean) = withContext(Dispatchers.IO) {
        val current = videoDao.getVideoById(videoId)?.video ?: return@withContext
        val partFile = DriveDownloadWorker.partFileFor(context, videoId)
        val existingBytes = if (partFile.exists()) partFile.length() else 0L

        videoDao.updateDownloadProgress(
            id = videoId,
            status = DownloadStatus.DOWNLOADING,
            downloadedBytes = existingBytes,
            errorReason = null
        )

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<DriveDownloadWorker>()
            .setInputData(Data.Builder().putLong(DriveDownloadWorker.KEY_VIDEO_ID, videoId).build())
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniqueWork(workName(videoId), ExistingWorkPolicy.REPLACE, request)
    }

    suspend fun pauseDownload(videoId: Long) = withContext(Dispatchers.IO) {
        workManager.cancelUniqueWork(workName(videoId))
        val partFile = DriveDownloadWorker.partFileFor(context, videoId)
        val existingBytes = if (partFile.exists()) partFile.length() else 0L
        videoDao.updateDownloadProgress(
            id = videoId,
            status = DownloadStatus.PAUSED,
            downloadedBytes = existingBytes,
            errorReason = null
        )
    }

    suspend fun cancelDownload(videoId: Long) = withContext(Dispatchers.IO) {
        workManager.cancelUniqueWork(workName(videoId))
        DriveDownloadWorker.partFileFor(context, videoId).delete()
        videoDao.updateDownloadProgress(
            id = videoId,
            status = DownloadStatus.NONE,
            downloadedBytes = 0L,
            errorReason = null
        )
    }

    /**
     * F24: Deletes ONLY the local downloaded copy. Returns the card to Drive streaming mode.
     * File in Google Drive is NEVER touched.
     */
    suspend fun deleteLocalDownload(video: VideoEntity) = withContext(Dispatchers.IO) {
        workManager.cancelUniqueWork(workName(video.id))
        DriveDownloadWorker.partFileFor(context, video.id).delete()

        val local = video.pathLokal
        if (!local.isNullOrBlank()) {
            runCatching {
                if (local.startsWith("content://")) {
                    context.contentResolver.delete(Uri.parse(local), null, null)
                } else {
                    File(local).delete()
                }
            }
        }

        videoDao.updateDownloadCompleted(
            id = video.id,
            localPath = null,
            status = DownloadStatus.NONE,
            downloadedBytes = 0L
        )
    }
}
