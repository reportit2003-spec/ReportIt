package com.example.reportit.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.reportit.data.local.db.entity.ComplaintEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ComplaintDao {

    /** Reactive stream: emits a new list whenever the table changes for this user. */
    @Query("SELECT * FROM cached_complaints WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeComplaints(userId: String): Flow<List<ComplaintEntity>>

    /** One-shot fetch for the current cache (used on first load / error fallback). */
    @Query("SELECT * FROM cached_complaints WHERE userId = :userId ORDER BY createdAt DESC")
    suspend fun getComplaints(userId: String): List<ComplaintEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(complaints: List<ComplaintEntity>)

    @Query("DELETE FROM cached_complaints WHERE userId = :userId")
    suspend fun clearForUser(userId: String)

    /** Atomically replaces all cached complaints for a user with a fresh network result. */
    @Transaction
    suspend fun replaceAll(userId: String, complaints: List<ComplaintEntity>) {
        clearForUser(userId)
        insertAll(complaints)
    }

    @Query("DELETE FROM cached_complaints")
    suspend fun clearAll()
}
