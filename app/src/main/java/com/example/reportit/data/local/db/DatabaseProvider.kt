package com.example.reportit.data.local.db

import android.content.Context
import androidx.room.Room

object DatabaseProvider {

    @Volatile
    private var instance: AppDatabase? = null

    fun getDatabase(context: Context): AppDatabase {
        if (instance != null) {
            return instance!!
        }

        synchronized(this) {
            if (instance == null) {
                val database = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "reportit.db"
                )
                    // Add a migration here if the database structure changes.
                    .fallbackToDestructiveMigration()
                    .build()

                instance = database
            }
            return instance!!
        }
    }
}
