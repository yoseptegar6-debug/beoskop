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

    @Transaction
    @Query("SELECT * FROM videos ORDER BY tanggalDitambah DESC")
    fun observeAllVideos(): Flow<List<VideoWithProgress>>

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

    @Query("SELECT * FROM videos")
    suspend fun getAllVideoEntities(): List<VideoEntity>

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

    @Query("DELETE FROM videos WHERE id = :id")
    suspend fun deleteVideoById(id: Long)

    @Upsert
    suspend fun upsertProgress(progress: ProgressEntity)

    @Query("DELETE FROM progress WHERE videoId = :videoId")
    suspend fun clearProgress(videoId: Long)
}
