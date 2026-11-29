package com.beoskop.player.data.db

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

data class VideoWithProgress(
    @Embedded val video: VideoEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "videoId"
    )
    val progress: ProgressEntity?,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = VideoGenreCrossRef::class,
            parentColumn = "videoId",
            entityColumn = "genreId"
        )
    )
    val genres: List<GenreEntity> = emptyList()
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

data class SerialWithEpisodes(
    @Embedded val serial: SerialEntity,
    @Relation(
        entity = VideoEntity::class,
        parentColumn = "id",
        entityColumn = "serialId"
    )
    val episodes: List<VideoWithProgress> = emptyList(),
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = SerialGenreCrossRef::class,
            parentColumn = "serialId",
            entityColumn = "genreId"
        )
    )
    val genres: List<GenreEntity> = emptyList()
) {
    val sortedEpisodes: List<VideoWithProgress>
        get() = episodes.sortedWith(
            compareBy<VideoWithProgress> { it.video.musim ?: 1 }
                .thenBy { it.video.episode ?: Int.MAX_VALUE }
                .thenBy { it.video.judul }
        )

    val displayPosterPath: String?
        get() = serial.pathPoster ?: sortedEpisodes.firstOrNull()?.displayArtworkPath

    val seasonNumbers: List<Int>
        get() = sortedEpisodes.map { it.video.musim ?: 1 }.distinct().sorted()

    val nextUnfinishedEpisode: VideoWithProgress?
        get() {
            val sorted = sortedEpisodes
            // Prefer the most recently watched unfinished episode
            val inProgress = sorted
                .filter { (it.progress?.posisiMs ?: 0L) > 0L && it.progress?.selesai != true }
                .maxByOrNull { it.progress?.terakhirDitonton ?: 0L }
            if (inProgress != null) return inProgress
            // Otherwise first episode not yet finished
            return sorted.firstOrNull { it.progress?.selesai != true } ?: sorted.firstOrNull()
        }

    val lastWatchedAt: Long
        get() = episodes.maxOfOrNull { it.progress?.terakhirDitonton ?: 0L } ?: 0L

    val latestAddedAt: Long
        get() = episodes.maxOfOrNull { it.video.tanggalDitambah } ?: serial.dibuat

    val resolvedYear: Int?
        get() = serial.tahun ?: episodes.mapNotNull { it.video.tahun }.minOrNull()

    val resolvedCountry: String?
        get() = serial.negara?.takeIf { it.isNotBlank() }
            ?: episodes.firstNotNullOfOrNull { it.video.negara?.takeIf { c -> c.isNotBlank() } }
}

data class KoleksiWithVideos(
    @Embedded val koleksi: KoleksiEntity,
    @Relation(
        entity = VideoEntity::class,
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = KoleksiVideoCrossRef::class,
            parentColumn = "koleksiId",
            entityColumn = "videoId"
        )
    )
    val videos: List<VideoWithProgress> = emptyList()
) {
    val coverArtworkPath: String?
        get() = videos.firstOrNull()?.displayArtworkPath
}
