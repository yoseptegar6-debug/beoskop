package com.beoskop.player.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "serials",
    indices = [Index(value = ["judul"])]
)
data class SerialEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val judul: String,
    val pathPoster: String? = null,
    val tahun: Int? = null,
    val negara: String? = null,
    val dibuat: Long = System.currentTimeMillis()
)
