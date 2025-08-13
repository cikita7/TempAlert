// src/main/java/edu/project/tempalert/data/local/CuacaDatabase.kt
package edu.project.tempalert.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [CuacaEntity::class], version = 1, exportSchema = false)
abstract class CuacaDatabase : RoomDatabase() {
    abstract fun cuacaDao(): CuacaDao

    companion object {
        @Volatile
        private var INSTANCE: CuacaDatabase? = null

        fun getDatabase(context: Context): CuacaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    CuacaDatabase::class.java,
                    "cuaca_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}