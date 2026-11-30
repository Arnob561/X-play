package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [TrackEntity::class, StarredArtistEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class XplayDatabase : RoomDatabase() {
  abstract fun xplayDao(): XplayDao

  companion object {
    @Volatile
    private var INSTANCE: XplayDatabase? = null

    fun getInstance(context: Context): XplayDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          XplayDatabase::class.java,
          "xplay_library.db",
        ).build().also { INSTANCE = it }
      }
  }
}
