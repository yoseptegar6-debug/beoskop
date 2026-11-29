package com.beoskop.player.data.drive

import java.util.Locale

data class DriveImageCandidate(
    val id: String,
    val name: String
)

/**
 * Pure-Kotlin matcher that matches custom poster images (.jpg/.jpeg/.png/.webp)
 * stored alongside videos in the same Google Drive folder.
 */
object DrivePosterMatcher {
    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp")
    private val genericSeriesNames = setOf("poster", "cover", "folder")

    fun isImageFile(fileName: String): Boolean {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        return ext in imageExtensions
    }

    fun extensionOf(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "jpg").lowercase(Locale.US)
        return if (ext in imageExtensions) ext else "jpg"
    }

    fun findMatchingImage(
        videoFileName: String,
        imagesInSameFolder: List<DriveImageCandidate>,
        serialTitle: String? = null
    ): DriveImageCandidate? {
        if (imagesInSameFolder.isEmpty()) return null
        val videoStem = videoFileName.substringBeforeLast('.', videoFileName).trim().lowercase(Locale.US)
        if (videoStem.isBlank()) return null

        val validImages = imagesInSameFolder.filter { isImageFile(it.name) }
        if (validImages.isEmpty()) return null

        // 1. Exact basename match: "Film Langka (2024).mp4" -> "Film Langka (2024).jpg"
        validImages.firstOrNull {
            it.name.substringBeforeLast('.', it.name).trim().lowercase(Locale.US) == videoStem
        }?.let { return it }

        // 2. Basename + poster suffix: "<stem>-poster.jpg", "<stem>_poster.png", "<stem>.poster.webp"
        val posterSuffixed = setOf("$videoStem-poster", "${videoStem}_poster", "$videoStem.poster")
        validImages.firstOrNull {
            it.name.substringBeforeLast('.', it.name).trim().lowercase(Locale.US) in posterSuffixed
        }?.let { return it }

        // 3. For Serials only: match series title ("Breaking Bad.jpg") or generic folder poster ("poster.jpg")
        val cleanSeries = serialTitle?.trim()?.lowercase(Locale.US)
        if (!cleanSeries.isNullOrBlank()) {
            validImages.firstOrNull {
                it.name.substringBeforeLast('.', it.name).trim().lowercase(Locale.US) == cleanSeries
            }?.let { return it }

            validImages.firstOrNull {
                it.name.substringBeforeLast('.', it.name).trim().lowercase(Locale.US) in genericSeriesNames
            }?.let { return it }
        }

        return null
    }

    fun upgradeThumbnailSize(thumbnailLink: String, sizePx: Int = 640): String {
        return thumbnailLink.replace(Regex("=s\\d+(-[a-zA-Z0-9]+)?$"), "=s$sizePx")
    }
}
