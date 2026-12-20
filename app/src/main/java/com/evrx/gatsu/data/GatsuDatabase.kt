package com.evrx.gatsu.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [DocumentEntity::class], version = 1, exportSchema = false)
abstract class GatsuDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao

    companion object {
        @Volatile private var instance: GatsuDatabase? = null

        fun get(context: Context): GatsuDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GatsuDatabase::class.java,
                    "gatsu.db"
                ).build().also { instance = it }
            }
    }
}
