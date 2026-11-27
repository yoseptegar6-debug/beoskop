package com.beoskop.player.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "videos",
    indices = [Index(value = ["uri"], unique = true)]
)
data class VideoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val uri: String,
    val judul: String,
    val namaFile: String,
    val folderTreeUri: String? = null,
    val durasiMs: Long = 0L,
    val lebar: Int = 0,
    val tinggi: Int = 0,
    val ukuranByte: Long = 0L,
    val tanggalDitambah: Long = System.currentTimeMillis(),
    val pathPoster: String? = null,
    val pathThumbnail: String? = null,
    val fileTersedia: Boolean = true
)
