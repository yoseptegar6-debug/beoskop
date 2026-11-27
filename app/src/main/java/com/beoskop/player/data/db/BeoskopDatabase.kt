package com.beoskop.player.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [VideoEntity::class, ProgressEntity::class],
    version = 1,
    exportSchema = false
)
abstract class BeoskopDatabase : RoomDatabase() {
    abstract fun videoDao(): VideoDao
}
