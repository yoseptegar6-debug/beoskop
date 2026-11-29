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
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BeoskopDatabase {
        backupDatabaseBeforeMigration(context)
        return Room.databaseBuilder(
            context,
            BeoskopDatabase::class.java,
            "beoskop.db"
        )
            .addMigrations(
                BeoskopDatabase.MIGRATION_1_2,
                BeoskopDatabase.MIGRATION_2_3
            )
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

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private fun backupDatabaseBeforeMigration(context: Context) {
        runCatching {
            val dbFile = context.getDatabasePath("beoskop.db")
            if (!dbFile.exists()) return
            val version = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            ).use { it.version }
            if (version < 3) {
                val backupFile = File(dbFile.parentFile, "beoskop_v${version}_backup.db")
                if (!backupFile.exists()) {
                    dbFile.copyTo(backupFile, overwrite = false)
                }
            }
        }
    }
}
