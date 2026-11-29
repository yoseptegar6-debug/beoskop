package com.beoskop.player.di

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.beoskop.player.data.db.BeoskopDatabase
import com.beoskop.player.data.db.VideoDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BeoskopDatabase {
        backupDatabaseBeforeV2Migration(context)
        return Room.databaseBuilder(
            context,
            BeoskopDatabase::class.java,
            "beoskop.db"
        )
            .addMigrations(BeoskopDatabase.MIGRATION_1_2)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    BeoskopDatabase.seedBuiltinGenres(db)
                }

                override fun onOpen(db: SupportSQLiteDatabase) {
                    super.onOpen(db)
                    BeoskopDatabase.seedBuiltinGenres(db)
                }
            })
            .build()
    }

    @Provides
    @Singleton
    fun provideVideoDao(database: BeoskopDatabase): VideoDao = database.videoDao()

    /**
     * Safety backup of v1.0 database file prior to v1 -> v2 migration (per PRD v1.1 Risk #2).
     */
    private fun backupDatabaseBeforeV2Migration(context: Context) {
        runCatching {
            val dbFile = context.getDatabasePath("beoskop.db")
            if (!dbFile.exists()) return
            val backupFile = File(dbFile.parentFile, "beoskop_v1_backup.db")
            if (backupFile.exists()) return
            val version = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            ).use { it.version }
            if (version < 2) {
                dbFile.copyTo(backupFile, overwrite = false)
            }
        }
    }
}
