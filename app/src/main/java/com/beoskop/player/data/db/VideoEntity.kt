package com.beoskop.player.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object MediaJenis {
    const val FILM = "film"
    const val SERIAL = "serial"
}

object MediaSumber {
    const val LOKAL = "lokal"
    const val DRIVE = "drive"
}

object DownloadStatus {
    const val NONE = "tidak_ada"
    const val DOWNLOADING = "mengunduh"
    const val PAUSED = "dijeda"
    const val COMPLETED = "selesai"
    const val FAILED = "gagal"
    const val RESTRICTED = "dibatasi"
}

@Entity(
    tableName = "videos",
    indices = [
        Index(value = ["uri"], unique = true),
        Index(value = ["serialId"]),
        Index(value = ["driveFileId"])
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
    // v1.1 columns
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
    val jenisDiubahManual: Boolean = false,
    // v1.2 columns (Google Drive & TMDB)
    @ColumnInfo(defaultValue = "'lokal'")
    val sumber: String = MediaSumber.LOKAL,
    val driveFileId: String? = null,
    val driveFolderId: String? = null,
    val pathLokal: String? = null,
    @ColumnInfo(defaultValue = "'tidak_ada'")
    val statusUnduh: String = DownloadStatus.NONE,
    @ColumnInfo(defaultValue = "0")
    val ukuranUnduhByte: Long = 0L,
    val downloadErrorReason: String? = null,
    val tmdbId: Int? = null,
    val sinopsis: String? = null,
    val rating: Float? = null,
    @ColumnInfo(defaultValue = "''")
    val dieditManual: String = ""
) {
    val isDrive: Boolean get() = sumber == MediaSumber.DRIVE
    val isDownloadedLocal: Boolean get() = isDrive && statusUnduh == DownloadStatus.COMPLETED && !pathLokal.isNullOrBlank()
    val downloadFraction: Float
        get() = if (ukuranByte > 0L) (ukuranUnduhByte.toFloat() / ukuranByte.toFloat()).coerceIn(0f, 1f) else 0f
}
