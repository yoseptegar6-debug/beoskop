package com.beoskop.player.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        VideoEntity::class,
        ProgressEntity::class,
        SerialEntity::class,
        GenreEntity::class,
        VideoGenreCrossRef::class,
        SerialGenreCrossRef::class,
        KoleksiEntity::class,
        KoleksiVideoCrossRef::class
    ],
    version = 3,
    exportSchema = false
)
abstract class BeoskopDatabase : RoomDatabase() {
    abstract fun videoDao(): VideoDao

    companion object {
        val BUILTIN_GENRES: List<String> = listOf(
            "Action",
            "Adventure",
            "Animation",
            "Anime",
            "Comedy",
            "Crime",
            "Documentary",
            "Drama",
            "Family",
            "Fantasy",
            "History",
            "Horror",
            "Kids",
            "Music",
            "Mystery",
            "Reality",
            "Romance",
            "Science Fiction",
            "Thriller",
            "War",
            "Western"
        )

        fun seedBuiltinGenres(db: SupportSQLiteDatabase) {
            for (name in BUILTIN_GENRES) {
                db.execSQL(
                    "INSERT OR IGNORE INTO `genres` (`nama`, `bawaan`) VALUES (?, 1)",
                    arrayOf(name)
                )
            }
        }

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `jenis` TEXT NOT NULL DEFAULT 'film'")
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `serialId` INTEGER")
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `musim` INTEGER")
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `episode` INTEGER")
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `tahun` INTEGER")
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `negara` TEXT")
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `favorit` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `daftarTonton` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `jenisDiubahManual` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_videos_serialId` ON `videos` (`serialId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `serials` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `judul` TEXT NOT NULL,
                        `pathPoster` TEXT,
                        `tahun` INTEGER,
                        `negara` TEXT,
                        `dibuat` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_serials_judul` ON `serials` (`judul`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `genres` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nama` TEXT NOT NULL,
                        `bawaan` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_genres_nama` ON `genres` (`nama`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `video_genres` (
                        `videoId` INTEGER NOT NULL,
                        `genreId` INTEGER NOT NULL,
                        PRIMARY KEY(`videoId`, `genreId`),
                        FOREIGN KEY(`videoId`) REFERENCES `videos`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`genreId`) REFERENCES `genres`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_video_genres_videoId` ON `video_genres` (`videoId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_video_genres_genreId` ON `video_genres` (`genreId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `serial_genres` (
                        `serialId` INTEGER NOT NULL,
                        `genreId` INTEGER NOT NULL,
                        PRIMARY KEY(`serialId`, `genreId`),
                        FOREIGN KEY(`serialId`) REFERENCES `serials`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`genreId`) REFERENCES `genres`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_serial_genres_serialId` ON `serial_genres` (`serialId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_serial_genres_genreId` ON `serial_genres` (`genreId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `koleksi` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nama` TEXT NOT NULL,
                        `dibuat` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `koleksi_video` (
                        `koleksiId` INTEGER NOT NULL,
                        `videoId` INTEGER NOT NULL,
                        `urutan` INTEGER NOT NULL,
                        PRIMARY KEY(`koleksiId`, `videoId`),
                        FOREIGN KEY(`koleksiId`) REFERENCES `koleksi`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`videoId`) REFERENCES `videos`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_koleksi_video_koleksiId` ON `koleksi_video` (`koleksiId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_koleksi_video_videoId` ON `koleksi_video` (`videoId`)")

                seedBuiltinGenres(db)
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `sumber` TEXT NOT NULL DEFAULT 'lokal'")
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `driveFileId` TEXT")
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `driveFolderId` TEXT")
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `pathLokal` TEXT")
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `statusUnduh` TEXT NOT NULL DEFAULT 'tidak_ada'")
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `ukuranUnduhByte` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `downloadErrorReason` TEXT")
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `tmdbId` INTEGER")
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `sinopsis` TEXT")
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `rating` REAL")
                db.execSQL("ALTER TABLE `videos` ADD COLUMN `dieditManual` TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_videos_driveFileId` ON `videos` (`driveFileId`)")

                db.execSQL("ALTER TABLE `serials` ADD COLUMN `tmdbId` INTEGER")
                db.execSQL("ALTER TABLE `serials` ADD COLUMN `sinopsis` TEXT")
                db.execSQL("ALTER TABLE `serials` ADD COLUMN `rating` REAL")
                db.execSQL("ALTER TABLE `serials` ADD COLUMN `dieditManual` TEXT NOT NULL DEFAULT ''")
            }
        }
    }
}
