package com.example.cityexplorer.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.cityexplorer.model.Place

/**
 * Classe principale del database Room dell'applicazione.
 * Astrazione sopra SQLite che fornisce l'accesso sicuro ai DAO.
 * Implementata secondo il pattern Singleton per evitare conflitti di concorrenza.
 */
@Database(entities = [Place::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun placeDao(): PlaceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "city_explorer_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}