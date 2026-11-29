package com.beoskop.player.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "genres",
    indices = [Index(value = ["nama"], unique = true)]
)
data class GenreEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val nama: String,
    val bawaan: Boolean = false
)

@Entity(
    tableName = "video_genres",
    primaryKeys = ["videoId", "genreId"],
    foreignKeys = [
        ForeignKey(
            entity = VideoEntity::class,
            parentColumns = ["id"],
            childColumns = ["videoId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = GenreEntity::class,
            parentColumns = ["id"],
            childColumns = ["genreId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["videoId"]),
        Index(value = ["genreId"])
    ]
)
data class VideoGenreCrossRef(
    val videoId: Long,
    val genreId: Long
)

@Entity(
    tableName = "serial_genres",
    primaryKeys = ["serialId", "genreId"],
    foreignKeys = [
        ForeignKey(
            entity = SerialEntity::class,
            parentColumns = ["id"],
            childColumns = ["serialId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = GenreEntity::class,
            parentColumns = ["id"],
            childColumns = ["genreId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["serialId"]),
        Index(value = ["genreId"])
    ]
)
data class SerialGenreCrossRef(
    val serialId: Long,
    val genreId: Long
)
