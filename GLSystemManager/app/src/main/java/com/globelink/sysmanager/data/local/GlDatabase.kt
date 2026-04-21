package com.globelink.sysmanager.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ActionLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GlDatabase : RoomDatabase() {

    abstract fun actionLogDao(): ActionLogDao

    companion object {
        @Volatile private var INSTANCE: GlDatabase? = null

        fun getInstance(context: Context): GlDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GlDatabase::class.java,
                    "gl_system_manager.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
