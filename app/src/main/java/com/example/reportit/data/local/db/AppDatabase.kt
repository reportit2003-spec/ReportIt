package com.example.reportit.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.reportit.data.local.db.dao.ComplaintDao
import com.example.reportit.data.local.db.dao.DraftComplaintDao
import com.example.reportit.data.local.db.entity.ComplaintEntity
import com.example.reportit.data.local.db.entity.DraftComplaintEntity

@Database(
    entities = [ComplaintEntity::class, DraftComplaintEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun complaintDao(): ComplaintDao
    abstract fun draftComplaintDao(): DraftComplaintDao
}
