package com.beoskop.player.data.db

import androidx.room.Embedded
import androidx.room.Relation

data class VideoWithProgress(
    @Embedded val video: VideoEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "videoId"
    )
    val progress: ProgressEntity?
) {
    val progressFraction: Float
        get() {
            val pos = progress?.posisiMs ?: 0L
            val dur = video.durasiMs
            if (dur <= 0L || pos <= 0L) return 0f
            return (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
        }

    val displayArtworkPath: String?
        get() = video.pathPoster ?: video.pathThumbnail
}
