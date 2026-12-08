package com.example.reportit.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.reportit.data.local.db.entity.DraftComplaintEntity

@Dao
interface DraftComplaintDao {

    /** Returns the single saved draft, or null if none exists. */
    @Query("SELECT * FROM draft_complaints WHERE id = 1 LIMIT 1")
    suspend fun getDraft(): DraftComplaintEntity?

    /** Saves (or overwrites) the draft. id is always 1, so REPLACE removes the old row first. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDraft(draft: DraftComplaintEntity)

    /** Removes the draft after the complaint is successfully submitted. */
    @Query("DELETE FROM draft_complaints WHERE id = 1")
    suspend fun clearDraft()
}
