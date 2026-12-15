package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CallInteractionLogEntity::class,
        MessageInteractionLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CommInteractionDatabase : RoomDatabase() {

    abstract fun commInteractionDao(): CommInteractionDao

    companion object {
        private const val DATABASE_NAME = "quhome_comm_private.db"

        @Volatile
        private var INSTANCE: CommInteractionDatabase? = null

        fun getInstance(context: Context): CommInteractionDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CommInteractionDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
