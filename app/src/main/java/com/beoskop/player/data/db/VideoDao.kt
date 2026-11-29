package com.beoskop.player.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoDao {

    // ===== VIDEOS =====

    @Transaction
    @Query("SELECT * FROM videos ORDER BY tanggalDitambah DESC")
    fun observeAllVideos(): Flow<List<VideoWithProgress>>

    @Transaction
    @Query("SELECT * FROM videos WHERE jenis = 'film' ORDER BY tanggalDitambah DESC")
    fun observeFilms(): Flow<List<VideoWithProgress>>

    @Transaction
    @Query("SELECT * FROM videos WHERE favorit = 1 ORDER BY tanggalDitambah DESC")
    fun observeFavorites(): Flow<List<VideoWithProgress>>

    @Transaction
    @Query("SELECT * FROM videos WHERE daftarTonton = 1 ORDER BY tanggalDitambah DESC")
    fun observeWatchlist(): Flow<List<VideoWithProgress>>

    @Transaction
    @Query(
        """
        SELECT v.* FROM videos v
        INNER JOIN progress p ON v.id = p.videoId
        WHERE p.posisiMs > 0 AND p.selesai = 0
        ORDER BY p.terakhirDitonton DESC
        """
    )
    fun observeContinueWatching(): Flow<List<VideoWithProgress>>

    @Transaction
    @Query(
        """
        SELECT v.* FROM videos v
        INNER JOIN progress p ON v.id = p.videoId
        ORDER BY p.terakhirDitonton DESC
        """
    )
    fun observeHistory(): Flow<List<VideoWithProgress>>

    @Transaction
    @Query(
        """
        SELECT v.* FROM videos v
        LEFT JOIN progress p ON v.id = p.videoId
        ORDER BY COALESCE(p.terakhirDitonton, 0) DESC, v.tanggalDitambah DESC
        LIMIT 1
        """
    )
    fun observeHeroVideo(): Flow<VideoWithProgress?>

    @Transaction
    @Query("SELECT * FROM videos WHERE id = :id LIMIT 1")
    fun observeVideoById(id: Long): Flow<VideoWithProgress?>

    @Transaction
    @Query("SELECT * FROM videos WHERE id = :id LIMIT 1")
    suspend fun getVideoById(id: Long): VideoWithProgress?

    @Query("SELECT * FROM videos WHERE uri = :uri LIMIT 1")
    suspend fun getVideoByUri(uri: String): VideoEntity?

    @Query("SELECT * FROM videos WHERE driveFileId = :driveFileId LIMIT 1")
    suspend fun getVideoByDriveFileId(driveFileId: String): VideoEntity?

    @Query("SELECT * FROM videos")
    suspend fun getAllVideoEntities(): List<VideoEntity>

    @Transaction
    @Query("SELECT * FROM videos WHERE serialId = :serialId ORDER BY COALESCE(musim, 1) ASC, COALESCE(episode, 9999) ASC, judul ASC")
    suspend fun getEpisodesForSerial(serialId: Long): List<VideoWithProgress>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertVideo(video: VideoEntity): Long

    @Update
    suspend fun updateVideo(video: VideoEntity)

    @Query("UPDATE videos SET judul = :newTitle WHERE id = :id")
    suspend fun updateTitle(id: Long, newTitle: String)

    @Query("UPDATE videos SET pathPoster = :posterPath WHERE id = :id")
    suspend fun updatePosterPath(id: Long, posterPath: String?)

    @Query("UPDATE videos SET pathThumbnail = :thumbnailPath WHERE id = :id")
    suspend fun updateThumbnailPath(id: Long, thumbnailPath: String?)

    @Query("UPDATE videos SET fileTersedia = :available WHERE id = :id")
    suspend fun updateAvailability(id: Long, available: Boolean)

    @Query("UPDATE videos SET favorit = :favorite WHERE id = :id")
    suspend fun updateFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE videos SET daftarTonton = :inWatchlist WHERE id = :id")
    suspend fun updateWatchlist(id: Long, inWatchlist: Boolean)

    @Query("UPDATE videos SET tahun = :year, negara = :country WHERE id = :id")
    suspend fun updateYearAndCountry(id: Long, year: Int?, country: String?)

    @Query("UPDATE videos SET dieditManual = :flags WHERE id = :id")
    suspend fun updateManualEditFlags(id: Long, flags: String)

    @Query("UPDATE serials SET dieditManual = :flags WHERE id = :serialId")
    suspend fun updateSerialManualEditFlags(serialId: Long, flags: String)

    @Query(
        """
        UPDATE videos
        SET statusUnduh = :status, ukuranUnduhByte = :downloadedBytes, downloadErrorReason = :errorReason
        WHERE id = :id
        """
    )
    suspend fun updateDownloadProgress(
        id: Long,
        status: String,
        downloadedBytes: Long,
        errorReason: String? = null
    )

    @Query(
        """
        UPDATE videos
        SET pathLokal = :localPath, statusUnduh = :status, ukuranUnduhByte = :downloadedBytes, downloadErrorReason = NULL
        WHERE id = :id
        """
    )
    suspend fun updateDownloadCompleted(
        id: Long,
        localPath: String?,
        status: String,
        downloadedBytes: Long
    )

    @Query(
        """
        UPDATE videos
        SET tmdbId = :tmdbId, sinopsis = :synopsis, rating = :rating, tahun = :year, negara = :country, pathPoster = :posterPath
        WHERE id = :id
        """
    )
    suspend fun updateVideoTmdbFields(
        id: Long,
        tmdbId: Int?,
        synopsis: String?,
        rating: Float?,
        year: Int?,
        country: String?,
        posterPath: String?
    )

    @Query(
        """
        UPDATE serials
        SET tmdbId = :tmdbId, sinopsis = :synopsis, rating = :rating, tahun = :year, negara = :country, pathPoster = :posterPath
        WHERE id = :serialId
        """
    )
    suspend fun updateSerialTmdbFields(
        serialId: Long,
        tmdbId: Int?,
        synopsis: String?,
        rating: Float?,
        year: Int?,
        country: String?,
        posterPath: String?
    )

    @Query(
        """
        UPDATE videos
        SET jenis = :jenis, serialId = :serialId, musim = :musim, episode = :episode, jenisDiubahManual = :manual
        WHERE id = :id
        """
    )
    suspend fun updateMediaKind(
        id: Long,
        jenis: String,
        serialId: Long?,
        musim: Int?,
        episode: Int?,
        manual: Boolean
    )

    @Query("UPDATE videos SET serialId = :targetSerialId WHERE serialId = :sourceSerialId")
    suspend fun moveEpisodesToSerial(sourceSerialId: Long, targetSerialId: Long)

    @Query("UPDATE videos SET serialId = NULL, jenis = 'film', musim = NULL, episode = NULL, jenisDiubahManual = 1 WHERE serialId = :serialId")
    suspend fun detachEpisodesFromSerial(serialId: Long)

    @Query("DELETE FROM videos WHERE id = :id")
    suspend fun deleteVideoById(id: Long)

    // ===== PROGRESS / HISTORY =====

    @Upsert
    suspend fun upsertProgress(progress: ProgressEntity)

    @Query("DELETE FROM progress WHERE videoId = :videoId")
    suspend fun clearProgress(videoId: Long)

    @Query("DELETE FROM progress")
    suspend fun clearAllProgress()

    // ===== SERIALS =====

    @Transaction
    @Query("SELECT * FROM serials ORDER BY judul ASC")
    fun observeAllSerials(): Flow<List<SerialWithEpisodes>>

    @Transaction
    @Query("SELECT * FROM serials WHERE id = :serialId LIMIT 1")
    fun observeSerialById(serialId: Long): Flow<SerialWithEpisodes?>

    @Transaction
    @Query("SELECT * FROM serials WHERE id = :serialId LIMIT 1")
    suspend fun getSerialById(serialId: Long): SerialWithEpisodes?

    @Query("SELECT * FROM serials WHERE LOWER(judul) = LOWER(:title) LIMIT 1")
    suspend fun findSerialByTitleIgnoreCase(title: String): SerialEntity?

    @Query("SELECT * FROM serials ORDER BY judul ASC")
    suspend fun getAllSerialEntities(): List<SerialEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSerial(serial: SerialEntity): Long

    @Query("UPDATE serials SET judul = :newTitle WHERE id = :serialId")
    suspend fun updateSerialTitle(serialId: Long, newTitle: String)

    @Query("UPDATE serials SET pathPoster = :posterPath WHERE id = :serialId")
    suspend fun updateSerialPoster(serialId: Long, posterPath: String?)

    @Query("UPDATE serials SET tahun = :year, negara = :country WHERE id = :serialId")
    suspend fun updateSerialYearAndCountry(serialId: Long, year: Int?, country: String?)

    @Query("DELETE FROM serials WHERE id = :serialId")
    suspend fun deleteSerialById(serialId: Long)

    @Query("DELETE FROM serials WHERE id NOT IN (SELECT DISTINCT serialId FROM videos WHERE serialId IS NOT NULL)")
    suspend fun deleteEmptySerials()

    // ===== GENRES =====

    @Query("SELECT * FROM genres ORDER BY nama ASC")
    fun observeAllGenres(): Flow<List<GenreEntity>>

    @Query("SELECT * FROM genres ORDER BY nama ASC")
    suspend fun getAllGenres(): List<GenreEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGenre(genre: GenreEntity): Long

    @Query("SELECT * FROM genres WHERE LOWER(nama) = LOWER(:name) LIMIT 1")
    suspend fun findGenreByName(name: String): GenreEntity?

    @Query("DELETE FROM genres WHERE id = :genreId AND bawaan = 0")
    suspend fun deleteCustomGenre(genreId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertVideoGenre(ref: VideoGenreCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertVideoGenres(refs: List<VideoGenreCrossRef>)

    @Query("DELETE FROM video_genres WHERE videoId = :videoId")
    suspend fun clearVideoGenres(videoId: Long)

    @Query("SELECT genreId FROM video_genres WHERE videoId = :videoId")
    suspend fun getGenreIdsForVideo(videoId: Long): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSerialGenre(ref: SerialGenreCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSerialGenres(refs: List<SerialGenreCrossRef>)

    @Query("DELETE FROM serial_genres WHERE serialId = :serialId")
    suspend fun clearSerialGenres(serialId: Long)

    @Query("SELECT genreId FROM serial_genres WHERE serialId = :serialId")
    suspend fun getGenreIdsForSerial(serialId: Long): List<Long>

    @Query("SELECT * FROM serial_genres")
    fun observeAllSerialGenreRefs(): Flow<List<SerialGenreCrossRef>>

    // ===== KOLEKSI (COLLECTIONS) =====

    @Transaction
    @Query("SELECT * FROM koleksi ORDER BY dibuat DESC")
    fun observeAllKoleksi(): Flow<List<KoleksiWithVideos>>

    @Transaction
    @Query("SELECT * FROM koleksi WHERE id = :koleksiId LIMIT 1")
    fun observeKoleksiById(koleksiId: Long): Flow<KoleksiWithVideos?>

    @Query("SELECT koleksiId FROM koleksi_video WHERE videoId = :videoId")
    fun observeKoleksiIdsForVideo(videoId: Long): Flow<List<Long>>

    @Insert
    suspend fun insertKoleksi(koleksi: KoleksiEntity): Long

    @Query("UPDATE koleksi SET nama = :nama WHERE id = :koleksiId")
    suspend fun renameKoleksi(koleksiId: Long, nama: String)

    @Query("DELETE FROM koleksi WHERE id = :koleksiId")
    suspend fun deleteKoleksi(koleksiId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertKoleksiVideos(refs: List<KoleksiVideoCrossRef>)

    @Query("DELETE FROM koleksi_video WHERE koleksiId = :koleksiId AND videoId = :videoId")
    suspend fun removeVideoFromKoleksi(koleksiId: Long, videoId: Long)

    @Query("SELECT COALESCE(MAX(urutan), -1) FROM koleksi_video WHERE koleksiId = :koleksiId")
    suspend fun getMaxKoleksiOrder(koleksiId: Long): Int
}
