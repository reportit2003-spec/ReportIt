package com.example.reportit.data.local.db

import android.content.Context
import androidx.room.Room

object DatabaseProvider {

    @Volatile
    private var instance: AppDatabase? = null

    fun getDatabase(context: Context): AppDatabase =
        instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "reportit.db"
            )
                // If you ever bump the schema version, add a migration here instead of
                // fallbackToDestructiveMigration() so user data is not lost.
                .fallbackToDestructiveMigration()
                .build()
                .also { instance = it }
        }
}
