package com.beoskop.player.di

import android.content.Context
import androidx.room.Room
import com.beoskop.player.data.db.BeoskopDatabase
import com.beoskop.player.data.db.VideoDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BeoskopDatabase {
        return Room.databaseBuilder(
            context,
            BeoskopDatabase::class.java,
            "beoskop.db"
        ).build()
    }

    @Provides
    @Singleton
    fun provideVideoDao(database: BeoskopDatabase): VideoDao = database.videoDao()
}
