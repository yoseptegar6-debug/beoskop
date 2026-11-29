package com.beoskop.player.data.scanner

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import androidx.media3.common.MimeTypes
import com.beoskop.player.data.db.MediaJenis
import com.beoskop.player.data.db.SerialEntity
import com.beoskop.player.data.db.VideoDao
import com.beoskop.player.data.db.VideoEntity
import com.beoskop.player.util.DetectedMediaKind
import com.beoskop.player.util.MediaFilenameParser
import com.beoskop.player.util.SubtitleTimeShifter
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class ExternalSubtitleFile(
    val uri: Uri,
    val displayName: String,
    val mimeType: String
)

@Singleton
class VideoScanner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val videoDao: VideoDao
) {
    private val supportedVideoExtensions = setOf(
        "mp4", "mkv", "webm", "avi", "mov", "m4v", "3gp", "ts", "flv", "wmv", "mpg", "mpeg"
    )

    private val postersDir: File
        get() = File(context.filesDir, "posters").apply { mkdirs() }

    private val thumbnailsDir: File
        get() = File(context.filesDir, "thumbnails").apply { mkdirs() }

    private val subtitlesCacheDir: File
        get() = File(context.cacheDir, "subtitles").apply { mkdirs() }

    fun hasMediaStoreVideoPermission(): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_VIDEO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Background task after v1 -> v2 migration: analyzes existing videos whose type was not
     * manually set, grouping episodes into SerialEntity while preserving custom titles, posters & progress.
     */
    suspend fun analyzeExistingVideosForV11() = withContext(Dispatchers.IO) {
        val all = videoDao.getAllVideoEntities()
        for (video in all) {
            if (video.jenisDiubahManual) continue
            val parsed = MediaFilenameParser.parse(video.namaFile)
            if (parsed.kind == DetectedMediaKind.SERIAL && !parsed.seriesTitle.isNullOrBlank()) {
                val serialId = getOrCreateSerialId(
                    seriesTitle = parsed.seriesTitle,
                    year = parsed.year,
                    fallbackPoster = video.pathPoster
                )
                videoDao.updateVideo(
                    video.copy(
                        jenis = MediaJenis.SERIAL,
                        serialId = serialId,
                        musim = parsed.season,
                        episode = parsed.episode,
                        tahun = video.tahun ?: parsed.year
                    )
                )
            } else if (video.tahun == null && parsed.year != null) {
                videoDao.updateVideo(video.copy(tahun = parsed.year))
            }
        }
    }

    suspend fun getOrCreateSerialId(
        seriesTitle: String,
        year: Int? = null,
        fallbackPoster: String? = null
    ): Long = withContext(Dispatchers.IO) {
        val trimmed = seriesTitle.trim()
        val existing = videoDao.findSerialByTitleIgnoreCase(trimmed)
        if (existing != null) {
            return@withContext existing.id
        }
        videoDao.insertSerial(
            SerialEntity(
                judul = trimmed,
                pathPoster = fallbackPoster,
                tahun = year,
                dibuat = System.currentTimeMillis()
            )
        )
    }

    suspend fun importDocumentUris(uris: List<Uri>): Int = withContext(Dispatchers.IO) {
        var addedCount = 0
        for (uri in uris) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            if (upsertFromUri(uri = uri, folderTreeUri = null)) {
                addedCount++
            }
        }
        addedCount
    }

    suspend fun scanSafFolder(treeUri: Uri): Int = withContext(Dispatchers.IO) {
        val rootDoc = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext 0
        val foundDocs = mutableListOf<DocumentFile>()
        collectVideoDocuments(rootDoc, foundDocs, maxDepth = 5)
        var addedCount = 0
        val treeUriStr = treeUri.toString()
        for (doc in foundDocs) {
            if (upsertFromDocumentFile(doc, treeUriStr)) {
                addedCount++
            }
        }
        addedCount
    }

    suspend fun scanMediaStore(): Int = withContext(Dispatchers.IO) {
        if (!hasMediaStoreVideoPermission()) return@withContext 0
        var addedCount = 0
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED
        )
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"
        runCatching {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val fileName = cursor.getString(nameCol) ?: "video_$mediaId.mp4"
                    if (!isVideoFileName(fileName)) continue

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        mediaId
                    )
                    val uriStr = contentUri.toString()
                    val existing = videoDao.getVideoByUri(uriStr)
                    if (existing != null) {
                        if (!existing.fileTersedia) {
                            videoDao.updateAvailability(existing.id, true)
                        }
                        if (existing.pathThumbnail == null && existing.pathPoster == null) {
                            val thumb = generateThumbnail(contentUri, existing.durasiMs)
                            if (thumb != null) videoDao.updateThumbnailPath(existing.id, thumb)
                        }
                        continue
                    }

                    val duration = cursor.getLong(durCol).coerceAtLeast(0L)
                    val width = cursor.getInt(widthCol).coerceAtLeast(0)
                    val height = cursor.getInt(heightCol).coerceAtLeast(0)
                    val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val dateAddedSec = cursor.getLong(dateCol)
                    val dateAddedMs = if (dateAddedSec > 0L) dateAddedSec * 1000L else System.currentTimeMillis()

                    val parsed = MediaFilenameParser.parse(fileName)
                    val serialId = if (parsed.kind == DetectedMediaKind.SERIAL && !parsed.seriesTitle.isNullOrBlank()) {
                        getOrCreateSerialId(parsed.seriesTitle, parsed.year)
                    } else null

                    val thumbPath = generateThumbnail(contentUri, duration)
                    val entity = VideoEntity(
                        uri = uriStr,
                        judul = parsed.displayTitle,
                        namaFile = fileName,
                        folderTreeUri = null,
                        durasiMs = duration,
                        lebar = width,
                        tinggi = height,
                        ukuranByte = size,
                        tanggalDitambah = dateAddedMs,
                        pathPoster = null,
                        pathThumbnail = thumbPath,
                        fileTersedia = true,
                        jenis = if (serialId != null) MediaJenis.SERIAL else MediaJenis.FILM,
                        serialId = serialId,
                        musim = parsed.season,
                        episode = parsed.episode,
                        tahun = parsed.year
                    )
                    val inserted = videoDao.insertVideo(entity)
                    if (inserted > 0L) addedCount++
                }
            }
        }
        addedCount
    }

    suspend fun refreshAvailability() = withContext(Dispatchers.IO) {
        val allVideos = videoDao.getAllVideoEntities()
        for (video in allVideos) {
            val available = isUriAccessible(Uri.parse(video.uri))
            if (available != video.fileTersedia) {
                videoDao.updateAvailability(video.id, available)
            }
        }
    }

    suspend fun copyPosterToInternal(prefix: String, entityId: Long, sourceUri: Uri, oldPosterPath: String?): String? =
        withContext(Dispatchers.IO) {
            val destFile = File(postersDir, "${prefix}_${entityId}_${System.currentTimeMillis()}.jpg")
            val copied = runCatching {
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
                destFile.exists() && destFile.length() > 0L
            }.getOrDefault(false)

            if (!copied) {
                destFile.delete()
                return@withContext null
            }

            if (!oldPosterPath.isNullOrBlank()) {
                runCatching { File(oldPosterPath).delete() }
            }
            destFile.absolutePath
        }

    suspend fun findMatchingSubtitles(video: VideoEntity): List<ExternalSubtitleFile> =
        withContext(Dispatchers.IO) {
            val treeStr = video.folderTreeUri ?: return@withContext emptyList()
            val treeUri = Uri.parse(treeStr)
            val rootDoc = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext emptyList()
            val videoStem = video.namaFile.substringBeforeLast('.', video.namaFile).lowercase(Locale.US)
            val results = mutableListOf<ExternalSubtitleFile>()
            collectMatchingSubtitles(rootDoc, videoStem, results, maxDepth = 5)
            results
        }

    suspend fun prepareSubtitleUri(
        sourceUri: Uri,
        mimeType: String,
        delayMs: Long
    ): Uri = withContext(Dispatchers.IO) {
        if (delayMs == 0L) return@withContext sourceUri
        val rawText = runCatching {
            context.contentResolver.openInputStream(sourceUri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull() ?: return@withContext sourceUri

        val shifted = SubtitleTimeShifter.shiftContent(rawText, delayMs)
        val ext = if (mimeType == MimeTypes.TEXT_VTT) "vtt" else "srt"
        val outFile = File(subtitlesCacheDir, "sub_${sourceUri.toString().hashCode()}_${delayMs}.$ext")
        outFile.writeText(shifted)
        Uri.fromFile(outFile)
    }

    fun detectSubtitleMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        return when (ext) {
            "vtt", "webvtt" -> MimeTypes.TEXT_VTT
            else -> MimeTypes.APPLICATION_SUBRIP
        }
    }

    fun getDisplayName(uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val name = cursor.getString(0)
                        if (!name.isNullOrBlank()) return name
                    }
                }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Video"
    }

    private suspend fun upsertFromDocumentFile(doc: DocumentFile, treeUriStr: String): Boolean {
        val uri = doc.uri
        val uriStr = uri.toString()
        val existing = videoDao.getVideoByUri(uriStr)
        if (existing != null) {
            if (!existing.fileTersedia || existing.folderTreeUri == null) {
                videoDao.updateVideo(
                    existing.copy(
                        fileTersedia = true,
                        folderTreeUri = existing.folderTreeUri ?: treeUriStr
                    )
                )
            }
            if (existing.pathThumbnail == null && existing.pathPoster == null) {
                val thumb = generateThumbnail(uri, existing.durasiMs)
                if (thumb != null) videoDao.updateThumbnailPath(existing.id, thumb)
            }
            return false
        }
        val fileName = doc.name ?: getDisplayName(uri)
        val size = doc.length().coerceAtLeast(0L)
        return extractAndInsert(uri, fileName, size, treeUriStr)
    }

    private suspend fun upsertFromUri(uri: Uri, folderTreeUri: String?): Boolean {
        val uriStr = uri.toString()
        val existing = videoDao.getVideoByUri(uriStr)
        if (existing != null) {
            if (!existing.fileTersedia) {
                videoDao.updateAvailability(existing.id, true)
            }
            return false
        }
        val (fileName, size) = queryNameAndSize(uri)
        return extractAndInsert(uri, fileName, size, folderTreeUri)
    }

    private suspend fun extractAndInsert(
        uri: Uri,
        fileName: String,
        size: Long,
        folderTreeUri: String?
    ): Boolean {
        var duration = 0L
        var width = 0
        var height = 0
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0
        } catch (_: Throwable) {
            // Containers like MKV/AVI may still play in ExoPlayer even if MediaMetadataRetriever fails
        } finally {
            runCatching { retriever.release() }
        }

        val parsed = MediaFilenameParser.parse(fileName)
        val serialId = if (parsed.kind == DetectedMediaKind.SERIAL && !parsed.seriesTitle.isNullOrBlank()) {
            getOrCreateSerialId(parsed.seriesTitle, parsed.year)
        } else null

        val thumbPath = generateThumbnail(uri, duration)
        val entity = VideoEntity(
            uri = uri.toString(),
            judul = parsed.displayTitle,
            namaFile = fileName,
            folderTreeUri = folderTreeUri,
            durasiMs = duration,
            lebar = width,
            tinggi = height,
            ukuranByte = size,
            tanggalDitambah = System.currentTimeMillis(),
            pathPoster = null,
            pathThumbnail = thumbPath,
            fileTersedia = true,
            jenis = if (serialId != null) MediaJenis.SERIAL else MediaJenis.FILM,
            serialId = serialId,
            musim = parsed.season,
            episode = parsed.episode,
            tahun = parsed.year
        )
        return videoDao.insertVideo(entity) > 0L
    }

    private fun generateThumbnail(uri: Uri, durationMs: Long): String? {
        val fileName = "thumb_${uri.toString().hashCode()}.jpg"
        val outFile = File(thumbnailsDir, fileName)
        if (outFile.exists() && outFile.length() > 0L) {
            return outFile.absolutePath
        }
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val targetUs = when {
                durationMs > 20_000L -> (durationMs * 150L).coerceAtMost(60_000_000L)
                durationMs > 2_000L -> durationMs * 500L
                else -> 1_000_000L
            }
            val frame = retriever.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return null
            val scaled = scaleBitmap(frame, maxDim = 480)
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            if (scaled !== frame) scaled.recycle()
            frame.recycle()
            outFile.absolutePath
        } catch (_: Throwable) {
            outFile.delete()
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun scaleBitmap(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        val largest = maxOf(w, h)
        if (largest <= maxDim) return src
        val ratio = maxDim.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(
            src,
            (w * ratio).toInt().coerceAtLeast(1),
            (h * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    private fun collectVideoDocuments(
        dir: DocumentFile,
        out: MutableList<DocumentFile>,
        maxDepth: Int
    ) {
        if (maxDepth < 0) return
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (child in children) {
            if (child.isDirectory) {
                collectVideoDocuments(child, out, maxDepth - 1)
            } else if (child.isFile) {
                val name = child.name.orEmpty()
                val mime = child.type.orEmpty()
                if (mime.startsWith("video/") || isVideoFileName(name)) {
                    out.add(child)
                }
            }
        }
    }

    private fun collectMatchingSubtitles(
        dir: DocumentFile,
        videoStemLower: String,
        out: MutableList<ExternalSubtitleFile>,
        maxDepth: Int
    ) {
        if (maxDepth < 0) return
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (child in children) {
            if (child.isDirectory) {
                collectMatchingSubtitles(child, videoStemLower, out, maxDepth - 1)
            } else if (child.isFile) {
                val name = child.name.orEmpty()
                val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
                if (ext == "srt" || ext == "vtt") {
                    val stem = name.substringBeforeLast('.', name).lowercase(Locale.US)
                    if (stem == videoStemLower || stem.startsWith("$videoStemLower.")) {
                        out.add(
                            ExternalSubtitleFile(
                                uri = child.uri,
                                displayName = name,
                                mimeType = detectSubtitleMimeType(name)
                            )
                        )
                    }
                }
            }
        }
    }

    private fun isVideoFileName(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        return ext in supportedVideoExtensions
    }

    private fun queryNameAndSize(uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "Video"
        var size = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)?.takeIf { it.isNotBlank() }?.let { name = it }
                    if (!cursor.isNull(1)) size = cursor.getLong(1)
                }
            }
        }
        return name to size
    }

    private fun isUriAccessible(uri: Uri): Boolean {
        return runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
        }.getOrDefault(false)
    }
}
