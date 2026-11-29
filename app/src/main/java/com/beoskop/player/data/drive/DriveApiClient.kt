package com.beoskop.player.data.drive

import android.content.Context
import android.net.Uri
import androidx.media3.common.MimeTypes
import com.beoskop.player.data.scanner.ExternalSubtitleFile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class DriveItem(
    val id: String,
    val name: String,
    val mimeType: String,
    val isFolder: Boolean,
    val sizeBytes: Long,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val canDownload: Boolean,
    val parentFolderId: String?,
    val isShortcut: Boolean = false,
    val thumbnailLink: String? = null
)

sealed interface DriveListResult {
    data class Success(val items: List<DriveItem>) : DriveListResult
    data class Error(val error: DriveApiError) : DriveListResult
}

sealed interface DriveFolderLookupResult {
    data class Found(val folder: DriveItem) : DriveFolderLookupResult
    data object NotFound : DriveFolderLookupResult
    data class Error(val error: DriveApiError) : DriveFolderLookupResult
}

@Singleton
class DriveApiClient @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val authManager: DriveAuthManager
) {
    private val driveSubCacheDir: File
        get() = File(context.cacheDir, "drive_subtitles").apply { mkdirs() }

    private val postersDir: File
        get() = File(context.filesDir, "posters").apply { mkdirs() }

    private val thumbnailsDir: File
        get() = File(context.filesDir, "thumbnails").apply { mkdirs() }

    private val videoExtensions = setOf(
        "mp4", "mkv", "webm", "avi", "mov", "m4v", "3gp", "ts", "flv", "wmv", "mpg", "mpeg"
    )

    fun mediaDownloadUrl(driveFileId: String): String {
        return "https://www.googleapis.com/drive/v3/files/$driveFileId?alt=media"
    }

    private val listFilterClause =
        "(mimeType = 'application/vnd.google-apps.folder' or " +
            "mimeType = 'application/vnd.google-apps.shortcut' or " +
            "mimeType contains 'video/' or " +
            "name contains '.mkv' or name contains '.mp4' or name contains '.avi' or name contains '.webm' or name contains '.mov')"

    private val listFields =
        "files(id,name,mimeType,size,videoMediaMetadata,capabilities(canDownload),parents,thumbnailLink,shortcutDetails(targetId,targetMimeType))"

    suspend fun listFolder(folderId: String = "root"): DriveListResult = withContext(Dispatchers.IO) {
        val query = "'$folderId' in parents and trashed = false and $listFilterClause"
        executeFileListQuery(query = query, fallbackParent = folderId)
    }

    suspend fun listSharedWithMe(): DriveListResult = withContext(Dispatchers.IO) {
        val query = "sharedWithMe = true and trashed = false and $listFilterClause"
        executeFileListQuery(query = query, fallbackParent = null)
    }

    /**
     * Finds the dedicated BEOSKOP folder (owned in My Drive or shared with this account)
     * so the Drive browser opens directly inside BEOSKOP without exposing other Drive folders.
     */
    suspend fun findBeoskopFolder(folderName: String = "BEOSKOP"): DriveFolderLookupResult = withContext(Dispatchers.IO) {
        val escaped = folderName.replace("'", "\\'")
        val query = "trashed = false and " +
            "(mimeType = 'application/vnd.google-apps.folder' or mimeType = 'application/vnd.google-apps.shortcut') and " +
            "name = '$escaped'"

        val url = "https://www.googleapis.com/drive/v3/files".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("fields", "files(id,name,mimeType,parents,ownedByMe,shared,shortcutDetails(targetId,targetMimeType))")
            .addQueryParameter("pageSize", "50")
            .addQueryParameter("supportsAllDrives", "true")
            .addQueryParameter("includeItemsFromAllDrives", "true")
            .build()
            .toString()

        when (val res = executeAuthorizedJsonGet(url)) {
            is RawJsonResult.Failure -> DriveFolderLookupResult.Error(res.error)
            is RawJsonResult.Success -> {
                val files = res.json.optJSONArray("files")
                val candidates = mutableListOf<Pair<DriveItem, Int>>()
                if (files != null) {
                    for (i in 0 until files.length()) {
                        val obj = files.optJSONObject(i) ?: continue
                        val item = parseDriveItem(obj, fallbackParent = null) ?: continue
                        if (!item.isFolder) continue
                        if (!item.name.equals(folderName, ignoreCase = true)) continue
                        val ownedByMe = obj.optBoolean("ownedByMe", false)
                        // Prefer owned folder first, then shared folder; prefer direct folder over shortcut.
                        val score = (if (ownedByMe) 10 else 5) + (if (!item.isShortcut) 2 else 0)
                        candidates.add(item to score)
                    }
                }
                val best = candidates.maxByOrNull { it.second }?.first
                if (best != null) {
                    DriveFolderLookupResult.Found(best)
                } else {
                    DriveFolderLookupResult.NotFound
                }
            }
        }
    }

    private suspend fun executeFileListQuery(query: String, fallbackParent: String?): DriveListResult {
        val url = "https://www.googleapis.com/drive/v3/files".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("fields", listFields)
            .addQueryParameter("orderBy", "folder,name")
            .addQueryParameter("pageSize", "200")
            .addQueryParameter("supportsAllDrives", "true")
            .addQueryParameter("includeItemsFromAllDrives", "true")
            .build()
            .toString()

        return when (val res = executeAuthorizedJsonGet(url)) {
            is RawJsonResult.Failure -> DriveListResult.Error(res.error)
            is RawJsonResult.Success -> {
                val files = res.json.optJSONArray("files")
                val list = buildList {
                    val seenIds = mutableSetOf<String>()
                    if (files != null) {
                        for (i in 0 until files.length()) {
                            val obj = files.optJSONObject(i) ?: continue
                            val item = parseDriveItem(obj, fallbackParent = fallbackParent) ?: continue
                            if ((item.isFolder || isVideo(item.name, item.mimeType)) && seenIds.add(item.id)) {
                                add(item)
                            }
                        }
                    }
                }.sortedWith(compareByDescending<DriveItem> { it.isFolder }.thenBy { it.name.lowercase(Locale.US) })
                DriveListResult.Success(list)
            }
        }
    }

    suspend fun getFileMetadata(driveFileId: String): Result<DriveItem> = withContext(Dispatchers.IO) {
        val url = "https://www.googleapis.com/drive/v3/files/$driveFileId".toHttpUrl().newBuilder()
            .addQueryParameter("fields", "id,name,mimeType,size,videoMediaMetadata,capabilities(canDownload),parents,thumbnailLink")
            .addQueryParameter("supportsAllDrives", "true")
            .build()
            .toString()

        when (val res = executeAuthorizedJsonGet(url)) {
            is RawJsonResult.Failure -> Result.failure(DriveException(res.error))
            is RawJsonResult.Success -> {
                val item = parseDriveItem(res.json, fallbackParent = null)
                if (item != null) Result.success(item) else Result.failure(IllegalStateException("Invalid Drive metadata"))
            }
        }
    }

    /**
     * Strictly matches .srt / .vtt subtitles in the SAME Drive folder whose stem matches this exact video
     * (exact stem match or stem + '.' language suffix like Movie.id.srt) so subtitles never leak to other videos!
     */
    suspend fun fetchStrictMatchingSubtitles(
        driveFolderId: String?,
        videoFileName: String
    ): List<ExternalSubtitleFile> = withContext(Dispatchers.IO) {
        if (driveFolderId.isNullOrBlank()) return@withContext emptyList()
        val videoStemLower = videoFileName.substringBeforeLast('.', videoFileName).lowercase(Locale.US)
        if (videoStemLower.isBlank()) return@withContext emptyList()

        val query = "'$driveFolderId' in parents and trashed = false and (name contains '.srt' or name contains '.vtt')"
        val url = "https://www.googleapis.com/drive/v3/files".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("fields", "files(id,name,mimeType)")
            .addQueryParameter("pageSize", "100")
            .addQueryParameter("supportsAllDrives", "true")
            .addQueryParameter("includeItemsFromAllDrives", "true")
            .build()
            .toString()

        val json = when (val res = executeAuthorizedJsonGet(url)) {
            is RawJsonResult.Success -> res.json
            is RawJsonResult.Failure -> return@withContext emptyList()
        }

        val files = json.optJSONArray("files") ?: return@withContext emptyList()
        val token = authManager.getAccessToken() ?: return@withContext emptyList()
        val matched = mutableListOf<ExternalSubtitleFile>()

        for (i in 0 until files.length()) {
            val obj = files.optJSONObject(i) ?: continue
            val subId = obj.optString("id")
            val subName = obj.optString("name")
            val ext = subName.substringAfterLast('.', "").lowercase(Locale.US)
            if (ext != "srt" && ext != "vtt") continue

            val subStemLower = subName.substringBeforeLast('.', subName).lowercase(Locale.US)
            // Strict per-video matching: exact basename or basename.<lang> (e.g., Film.id.srt)
            if (subStemLower != videoStemLower && !subStemLower.startsWith("$videoStemLower.")) {
                continue
            }

            val cachedFile = File(driveSubCacheDir, "dsub_${subId}.$ext")
            val downloaded = if (cachedFile.exists() && cachedFile.length() > 0L) {
                true
            } else {
                downloadSmallFile(subId, token, cachedFile)
            }
            if (downloaded) {
                val mime = if (ext == "vtt") MimeTypes.TEXT_VTT else MimeTypes.APPLICATION_SUBRIP
                matched.add(
                    ExternalSubtitleFile(
                        uri = Uri.fromFile(cachedFile),
                        displayName = subName,
                        mimeType = mime
                    )
                )
            }
        }
        matched
    }

    /**
     * Lists image files (.jpg/.jpeg/.png/.webp) inside a Google Drive folder for Layer 1 custom poster matching.
     */
    suspend fun listImagesInFolder(folderId: String?): List<DriveImageCandidate> = withContext(Dispatchers.IO) {
        if (folderId.isNullOrBlank()) return@withContext emptyList()
        val query = "'$folderId' in parents and trashed = false and " +
            "(mimeType contains 'image/' or name contains '.jpg' or name contains '.jpeg' or name contains '.png' or name contains '.webp')"
        val url = "https://www.googleapis.com/drive/v3/files".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("fields", "files(id,name,mimeType,shortcutDetails(targetId,targetMimeType))")
            .addQueryParameter("pageSize", "200")
            .addQueryParameter("supportsAllDrives", "true")
            .addQueryParameter("includeItemsFromAllDrives", "true")
            .build()
            .toString()

        val json = when (val res = executeAuthorizedJsonGet(url)) {
            is RawJsonResult.Success -> res.json
            is RawJsonResult.Failure -> return@withContext emptyList()
        }
        val files = json.optJSONArray("files") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until files.length()) {
                val obj = files.optJSONObject(i) ?: continue
                val rawId = obj.optString("id")
                val name = obj.optString("name")
                if (rawId.isBlank() || name.isBlank()) continue
                val rawMime = obj.optString("mimeType")
                val resolvedId = if (rawMime == "application/vnd.google-apps.shortcut") {
                    obj.optJSONObject("shortcutDetails")?.optString("targetId").orEmpty()
                } else rawId
                if (resolvedId.isNotBlank() && DrivePosterMatcher.isImageFile(name)) {
                    add(DriveImageCandidate(id = resolvedId, name = name))
                }
            }
        }
    }

    /**
     * Downloads a custom poster image from Google Drive into app-private storage (Layer 1).
     */
    suspend fun downloadDrivePoster(
        imageFileId: String,
        imageFileName: String,
        prefix: String,
        entityId: Long
    ): String? = withContext(Dispatchers.IO) {
        val token = authManager.getAccessToken() ?: return@withContext null
        val ext = DrivePosterMatcher.extensionOf(imageFileName)
        val dest = File(postersDir, "${prefix}_drive_${entityId}_${System.currentTimeMillis()}.$ext")
        val ok = downloadSmallFile(imageFileId, token, dest) || run {
            val fresh = authManager.getAccessToken(forceRefresh = true) ?: return@run false
            downloadSmallFile(imageFileId, fresh, dest)
        }
        if (ok) dest.absolutePath else {
            runCatching { dest.delete() }
            null
        }
    }

    /**
     * Downloads Google Drive's auto-generated video thumbnail as Layer 3 fallback when neither
     * a custom Drive poster nor a TMDB match is available.
     */
    suspend fun downloadDriveThumbnail(
        thumbnailLink: String,
        entityId: Long
    ): String? = withContext(Dispatchers.IO) {
        val upgraded = DrivePosterMatcher.upgradeThumbnailSize(thumbnailLink, 640)
        val dest = File(thumbnailsDir, "dthumb_${entityId}.jpg")
        val token = authManager.getAccessToken()

        val candidates = if (upgraded != thumbnailLink) listOf(upgraded, thumbnailLink) else listOf(thumbnailLink)
        for (url in candidates) {
            if (downloadUrlToFile(url, token, dest)) return@withContext dest.absolutePath
            if (downloadUrlToFile(url, null, dest)) return@withContext dest.absolutePath
        }
        runCatching { dest.delete() }
        null
    }

    private fun downloadUrlToFile(url: String, bearerToken: String?, dest: File): Boolean {
        return runCatching {
            val builder = Request.Builder().url(url).get()
            if (!bearerToken.isNullOrBlank()) {
                builder.header("Authorization", "Bearer $bearerToken")
            }
            okHttpClient.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use false
                val body = resp.body ?: return@use false
                body.byteStream().use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                dest.exists() && dest.length() > 0L
            }
        }.getOrDefault(false)
    }

    private fun downloadSmallFile(fileId: String, token: String, dest: File): Boolean {
        return runCatching {
            val req = Request.Builder()
                .url(mediaDownloadUrl(fileId))
                .header("Authorization", "Bearer $token")
                .get()
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use false
                val body = resp.body ?: return@use false
                body.byteStream().use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                dest.exists() && dest.length() > 0L
            }
        }.getOrDefault(false)
    }

    private fun parseDriveItem(obj: JSONObject, fallbackParent: String?): DriveItem? {
        val rawId = obj.optString("id")
        val name = obj.optString("name")
        if (rawId.isBlank() || name.isBlank()) return null
        val rawMime = obj.optString("mimeType")
        val isShortcut = rawMime == "application/vnd.google-apps.shortcut"
        val shortcutDetails = if (isShortcut) obj.optJSONObject("shortcutDetails") else null
        val resolvedId = if (isShortcut) shortcutDetails?.optString("targetId").orEmpty() else rawId
        val resolvedMime = if (isShortcut) shortcutDetails?.optString("targetMimeType").orEmpty() else rawMime
        if (resolvedId.isBlank()) return null

        val isFolder = resolvedMime == "application/vnd.google-apps.folder"
        val size = obj.optString("size").toLongOrNull() ?: 0L
        val videoMeta = obj.optJSONObject("videoMediaMetadata")
        val durationMs = videoMeta?.optString("durationMillis")?.toLongOrNull() ?: 0L
        val width = videoMeta?.optInt("width", 0) ?: 0
        val height = videoMeta?.optInt("height", 0) ?: 0
        val canDownload = obj.optJSONObject("capabilities")?.optBoolean("canDownload", true) ?: true
        val parent = obj.optJSONArray("parents")?.optString(0)?.takeIf { it.isNotBlank() } ?: fallbackParent
        val thumbnailLink = obj.optString("thumbnailLink").takeIf { it.isNotBlank() }

        return DriveItem(
            id = resolvedId,
            name = name,
            mimeType = resolvedMime,
            isFolder = isFolder,
            sizeBytes = size,
            durationMs = durationMs,
            width = width,
            height = height,
            canDownload = canDownload,
            parentFolderId = parent,
            isShortcut = isShortcut,
            thumbnailLink = thumbnailLink
        )
    }

    private fun isVideo(name: String, mimeType: String): Boolean {
        if (mimeType.startsWith("video/")) return true
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        return ext in videoExtensions
    }

    private sealed interface RawJsonResult {
        data class Success(val json: JSONObject) : RawJsonResult
        data class Failure(val error: DriveApiError) : RawJsonResult
    }

    private suspend fun executeAuthorizedJsonGet(url: String): RawJsonResult {
        var token = authManager.getAccessToken(forceRefresh = false)
            ?: return RawJsonResult.Failure(DriveApiError.Unauthorized)
        var didRefresh401 = false
        var attempt = 0

        while (attempt < 5) {
            attempt++
            val req = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .get()
                .build()

            val response = try {
                okHttpClient.newCall(req).execute()
            } catch (err: Throwable) {
                if (attempt < 5) {
                    delay(500L * (1 shl (attempt - 1)))
                    continue
                }
                return RawJsonResult.Failure(DriveApiError.Other(0, err.localizedMessage ?: "Network error"))
            }

            val code = response.code
            val isSuccess = response.isSuccessful
            val body = try {
                response.body?.string()
            } finally {
                response.close()
            }

            if (isSuccess && !body.isNullOrBlank()) {
                return RawJsonResult.Success(JSONObject(body))
            }
            val parsed = DriveErrorParser.parse(code, body)
            if (parsed is DriveApiError.Unauthorized && !didRefresh401) {
                didRefresh401 = true
                val fresh = authManager.getAccessToken(forceRefresh = true)
                if (!fresh.isNullOrBlank()) {
                    token = fresh
                    continue
                }
                return RawJsonResult.Failure(DriveApiError.Unauthorized)
            }
            if (parsed is DriveApiError.Retryable && attempt < 5) {
                delay(750L * (1 shl (attempt - 1)))
                continue
            }
            return RawJsonResult.Failure(parsed)
        }
        return RawJsonResult.Failure(DriveApiError.Retryable(503))
    }
}

class DriveException(val error: DriveApiError) : Exception(error.toString())
