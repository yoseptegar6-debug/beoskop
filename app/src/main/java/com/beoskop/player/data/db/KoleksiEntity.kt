package com.beoskop.player.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "koleksi")
data class KoleksiEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val nama: String,
    val dibuat: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "koleksi_video",
    primaryKeys = ["koleksiId", "videoId"],
    foreignKeys = [
        ForeignKey(
            entity = KoleksiEntity::class,
            parentColumns = ["id"],
            childColumns = ["koleksiId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = VideoEntity::class,
            parentColumns = ["id"],
            childColumns = ["videoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["koleksiId"]),
        Index(value = ["videoId"])
    ]
)
data class KoleksiVideoCrossRef(
    val koleksiId: Long,
    val videoId: Long,
    val urutan: Int = 0
)
