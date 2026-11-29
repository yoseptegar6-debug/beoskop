package com.beoskop.player.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object MediaJenis {
    const val FILM = "film"
    const val SERIAL = "serial"
}

@Entity(
    tableName = "videos",
    indices = [
        Index(value = ["uri"], unique = true),
        Index(value = ["serialId"])
    ]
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
    val fileTersedia: Boolean = true,
    // v1.1 columns (migrated from v1 -> v2)
    @ColumnInfo(defaultValue = "'film'")
    val jenis: String = MediaJenis.FILM,
    val serialId: Long? = null,
    val musim: Int? = null,
    val episode: Int? = null,
    val tahun: Int? = null,
    val negara: String? = null,
    @ColumnInfo(defaultValue = "0")
    val favorit: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val daftarTonton: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val jenisDiubahManual: Boolean = false
)
