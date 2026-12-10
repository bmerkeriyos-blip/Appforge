package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [ProjectEntity::class, BuildRecordEntity::class, CustomTemplateEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class StudioDatabase : RoomDatabase() {
  abstract fun projectDao(): ProjectDao
  abstract fun buildRecordDao(): BuildRecordDao
  abstract fun customTemplateDao(): CustomTemplateDao

  companion object {
    @Volatile private var INSTANCE: StudioDatabase? = null

    fun getInstance(context: Context): StudioDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                StudioDatabase::class.java,
                "appforge_x_studio.db",
              )
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
