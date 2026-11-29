package com.beoskop.player.data.drive

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.beoskop.player.R
import com.beoskop.player.data.db.DownloadStatus
import com.beoskop.player.data.db.VideoDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Resumable background Google Drive downloader using WorkManager + Foreground Service:
 * - Saves temporary `.part` file and resumes via HTTP Range header
 * - Checks free storage space before downloading
 * - Verifies final file size matches Drive size before finalizing into Movies/Beoskop (API 29+)
 *   or app-private offline folder (API 26-28)
 * - Handles 401 refresh, 403 restriction/quota, 404 deleted, and 429/5xx backoff
 */
@HiltWorker
class DriveDownloadWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted params: WorkerParameters,
    private val videoDao: VideoDao,
    private val driveApiClient: DriveApiClient,
    private val authManager: DriveAuthManager,
    private val okHttpClient: OkHttpClient
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_VIDEO_ID = "video_id"
        const val CHANNEL_ID = "beoskop_drive_downloads"

        fun partFileFor(context: Context, videoId: Long): File {
            val dir = File(context.filesDir, "drive_parts").apply { mkdirs() }
            return File(dir, "drive_$videoId.part")
        }
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val videoId = inputData.getLong(KEY_VIDEO_ID, -1L)
        if (videoId <= 0L) return@withContext Result.failure()

        val video = videoDao.getVideoById(videoId)?.video ?: return@withContext Result.failure()
        val driveFileId = video.driveFileId ?: return@withContext Result.failure()

        ensureNotificationChannel()
        setForeground(createForegroundInfo(videoId, video.judul, 0))

        // 1. Fetch fresh metadata to verify size & download permissions
        val metaResult = driveApiClient.getFileMetadata(driveFileId)
        val remoteMeta = metaResult.getOrElse { err ->
            val driveErr = (err as? DriveException)?.error
            handleDriveError(videoId, video.ukuranUnduhByte, driveErr)
            return@withContext Result.failure()
        }

        if (!remoteMeta.canDownload) {
            videoDao.updateDownloadProgress(
                id = videoId,
                status = DownloadStatus.RESTRICTED,
                downloadedBytes = 0L,
                errorReason = appContext.getString(R.string.drive_error_restricted)
            )
            return@withContext Result.failure()
        }

        val expectedSize = remoteMeta.sizeBytes.takeIf { it > 0L } ?: video.ukuranByte
        val partFile = partFileFor(appContext, videoId)

        // If Drive file size changed since we started .part, abort & notify user (PRD Section 3)
        if (video.ukuranByte > 0L && remoteMeta.sizeBytes > 0L && video.ukuranByte != remoteMeta.sizeBytes && partFile.exists()) {
            partFile.delete()
            videoDao.updateDownloadProgress(
                id = videoId,
                status = DownloadStatus.FAILED,
                downloadedBytes = 0L,
                errorReason = appContext.getString(R.string.drive_error_size_changed)
            )
            return@withContext Result.failure()
        }

        var existingBytes = if (partFile.exists()) partFile.length() else 0L
        if (expectedSize > 0L && existingBytes > expectedSize) {
            partFile.delete()
            existingBytes = 0L
        }

        // 2. Check free disk space (+50 MB safety buffer)
        val remaining = (expectedSize - existingBytes).coerceAtLeast(0L)
        if (remaining > 0L && !hasEnoughStorageSpace(remaining + 50L * 1024L * 1024L)) {
            videoDao.updateDownloadProgress(
                id = videoId,
                status = DownloadStatus.FAILED,
                downloadedBytes = existingBytes,
                errorReason = appContext.getString(R.string.drive_error_low_storage)
            )
            return@withContext Result.failure()
        }

        videoDao.updateDownloadProgress(
            id = videoId,
            status = DownloadStatus.DOWNLOADING,
            downloadedBytes = existingBytes,
            errorReason = null
        )

        var token = authManager.getAccessToken(forceRefresh = false)
        if (token.isNullOrBlank()) {
            videoDao.updateDownloadProgress(
                id = videoId,
                status = DownloadStatus.FAILED,
                downloadedBytes = existingBytes,
                errorReason = appContext.getString(R.string.drive_error_reauth)
            )
            return@withContext Result.failure()
        }

        var didRefresh401 = false
        var attempt = 0

        try {
            while (attempt < 5) {
                attempt++
                val reqBuilder = Request.Builder()
                    .url(driveApiClient.mediaDownloadUrl(driveFileId))
                    .header("Authorization", "Bearer $token")
                    .get()

                if (existingBytes > 0L) {
                    reqBuilder.header("Range", "bytes=$existingBytes-")
                }

                val resp = try {
                    okHttpClient.newCall(reqBuilder.build()).execute()
                } catch (_: Throwable) {
                    if (attempt < 5 && !isStopped) {
                        delay(1000L * (1 shl (attempt - 1)))
                        continue
                    }
                    videoDao.updateDownloadProgress(
                        id = videoId,
                        status = DownloadStatus.PAUSED,
                        downloadedBytes = existingBytes,
                        errorReason = appContext.getString(R.string.drive_error_disconnected)
                    )
                    return@withContext Result.retry()
                }

                if (!resp.isSuccessful) {
                    val code = resp.code
                    val errBody = try {
                        resp.body?.string()
                    } finally {
                        resp.close()
                    }
                    val parsed = DriveErrorParser.parse(code, errBody)
                    if (parsed is DriveApiError.Unauthorized && !didRefresh401) {
                        didRefresh401 = true
                        val fresh = authManager.getAccessToken(forceRefresh = true)
                        if (!fresh.isNullOrBlank()) {
                            token = fresh
                            continue
                        }
                    }
                    if (parsed is DriveApiError.Retryable && attempt < 5 && !isStopped) {
                        delay(1000L * (1 shl (attempt - 1)))
                        continue
                    }
                    handleDriveError(videoId, existingBytes, parsed)
                    return@withContext Result.failure()
                }

                resp.use { okResp ->
                    // If server returned 200 instead of 206, restart .part from byte 0
                    val append = okResp.code == 206 && existingBytes > 0L
                    if (!append) existingBytes = 0L

                    val body = okResp.body ?: return@withContext Result.failure()
                    var downloaded = existingBytes
                    var lastReportMs = 0L

                    FileOutputStream(partFile, append).use { fos ->
                        body.byteStream().use { input ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                if (isStopped) {
                                    val latest = videoDao.getVideoById(videoId)?.video
                                    if (latest?.statusUnduh == DownloadStatus.DOWNLOADING) {
                                        videoDao.updateDownloadProgress(
                                            id = videoId,
                                            status = DownloadStatus.PAUSED,
                                            downloadedBytes = downloaded,
                                            errorReason = null
                                        )
                                    }
                                    return@withContext Result.success()
                                }
                                val read = input.read(buffer)
                                if (read == -1) break
                                fos.write(buffer, 0, read)
                                downloaded += read

                                val now = System.currentTimeMillis()
                                if (now - lastReportMs >= 500L) {
                                    lastReportMs = now
                                    val pct = if (expectedSize > 0L) ((downloaded * 100L) / expectedSize).toInt().coerceIn(0, 100) else 0
                                    videoDao.updateDownloadProgress(
                                        id = videoId,
                                        status = DownloadStatus.DOWNLOADING,
                                        downloadedBytes = downloaded,
                                        errorReason = null
                                    )
                                    setForeground(createForegroundInfo(videoId, video.judul, pct))
                                }
                            }
                            fos.flush()
                        }
                    }

                    // 3. Verify final file size matches Drive size (PRD Section 4)
                    if (expectedSize > 0L && partFile.length() != expectedSize) {
                        partFile.delete()
                        videoDao.updateDownloadProgress(
                            id = videoId,
                            status = DownloadStatus.FAILED,
                            downloadedBytes = 0L,
                            errorReason = appContext.getString(R.string.drive_error_size_mismatch)
                        )
                        return@withContext Result.failure()
                    }

                    // 4. Move completed file to Movies/Beoskop (API 29+) or app offline folder (API 26-28)
                    val finalLocalLocation = moveCompletedFileToDestination(partFile, video.namaFile, remoteMeta.mimeType)
                    if (finalLocalLocation == null) {
                        videoDao.updateDownloadProgress(
                            id = videoId,
                            status = DownloadStatus.FAILED,
                            downloadedBytes = downloaded,
                            errorReason = appContext.getString(R.string.drive_error_save_failed)
                        )
                        return@withContext Result.failure()
                    }

                    partFile.delete()
                    videoDao.updateDownloadCompleted(
                        id = videoId,
                        localPath = finalLocalLocation,
                        status = DownloadStatus.COMPLETED,
                        downloadedBytes = expectedSize.coerceAtLeast(downloaded)
                    )
                    return@withContext Result.success()
                }
            }
            return@withContext Result.failure()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            videoDao.updateDownloadProgress(
                id = videoId,
                status = DownloadStatus.PAUSED,
                downloadedBytes = if (partFile.exists()) partFile.length() else existingBytes,
                errorReason = appContext.getString(R.string.drive_error_disconnected)
            )
            return@withContext Result.failure()
        }
    }

    private suspend fun handleDriveError(videoId: Long, downloadedBytes: Long, error: DriveApiError?) {
        when (error) {
            is DriveApiError.RestrictedByOwner -> {
                videoDao.updateDownloadProgress(
                    id = videoId,
                    status = DownloadStatus.RESTRICTED,
                    downloadedBytes = downloadedBytes,
                    errorReason = appContext.getString(R.string.drive_error_restricted)
                )
            }
            is DriveApiError.QuotaExceeded -> {
                videoDao.updateDownloadProgress(
                    id = videoId,
                    status = DownloadStatus.FAILED,
                    downloadedBytes = downloadedBytes,
                    errorReason = appContext.getString(R.string.drive_error_quota)
                )
            }
            is DriveApiError.FileNotFound -> {
                videoDao.updateDownloadProgress(
                    id = videoId,
                    status = DownloadStatus.FAILED,
                    downloadedBytes = downloadedBytes,
                    errorReason = appContext.getString(R.string.drive_error_not_found)
                )
            }
            is DriveApiError.Unauthorized -> {
                videoDao.updateDownloadProgress(
                    id = videoId,
                    status = DownloadStatus.FAILED,
                    downloadedBytes = downloadedBytes,
                    errorReason = appContext.getString(R.string.drive_error_reauth)
                )
            }
            else -> {
                videoDao.updateDownloadProgress(
                    id = videoId,
                    status = DownloadStatus.FAILED,
                    downloadedBytes = downloadedBytes,
                    errorReason = appContext.getString(R.string.drive_error_generic)
                )
            }
        }
    }

    private fun hasEnoughStorageSpace(requiredBytes: Long): Boolean {
        return runCatching {
            val targetDir = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Environment.getExternalStorageDirectory()
            } else {
                appContext.filesDir
            }
            val stat = StatFs(targetDir.absolutePath)
            stat.availableBytes >= requiredBytes
        }.getOrDefault(true)
    }

    private fun moveCompletedFileToDestination(partFile: File, fileName: String, mimeType: String): String? {
        val safeMime = mimeType.takeIf { it.startsWith("video/") } ?: "video/mp4"
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, safeMime)
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Beoskop")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = appContext.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching null
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(partFile).use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri.toString()
            }.getOrNull()
        } else {
            runCatching {
                val dir = File(appContext.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "Beoskop").apply { mkdirs() }
                val dest = File(dir, fileName)
                FileInputStream(partFile).use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                dest.absolutePath
            }.getOrNull()
        }
    }

    private fun ensureNotificationChannel() {
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            appContext.getString(R.string.drive_download_channel),
            NotificationManager.IMPORTANCE_LOW
        )
        nm.createNotificationChannel(channel)
    }

    private fun createForegroundInfo(videoId: Long, title: String, progress: Int): ForegroundInfo {
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(appContext.getString(R.string.drive_downloading_pct, progress))
            .setOngoing(true)
            .setProgress(100, progress, progress == 0)
            .build()

        val notifId = (20_000 + (videoId % 10_000)).toInt()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(notifId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(notifId, notification)
        }
    }
}
