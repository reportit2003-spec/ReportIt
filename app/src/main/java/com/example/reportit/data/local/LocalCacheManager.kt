package com.example.reportit.data.local

import android.content.Context
import com.example.reportit.data.local.db.AppDatabase
import com.example.reportit.data.local.db.DatabaseProvider
import com.example.reportit.data.local.db.entity.ComplaintEntity
import com.example.reportit.data.local.db.entity.DraftComplaintEntity
import com.example.reportit.data.model.Complaint
import com.example.reportit.data.model.DraftComplaint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

object LocalCacheManager {

    private lateinit var db: AppDatabase

    /** Called once from ReportItApplication.onCreate() — no other changes needed there. */
    fun init(context: Context) {
        db = DatabaseProvider.getDatabase(context)
    }

    // ─── Draft complaint ───────────────────────────────────────────────────────

    /** Persists the in-progress draft so it survives process death. */
    suspend fun saveDraft(draft: DraftComplaint) {
        db.draftComplaintDao().saveDraft(DraftComplaintEntity.fromDomain(draft))
    }

    /** Returns the saved draft, or null if the user has never started one. */
    suspend fun getDraft(): DraftComplaint? =
        db.draftComplaintDao().getDraft()?.toDomain()

    /** Called after a draft is successfully submitted to clean up the row. */
    suspend fun clearDraft() {
        db.draftComplaintDao().clearDraft()
    }

    // ─── Cached complaints (offline read) ─────────────────────────────────────

    /**
     * Replaces every cached complaint for [userId] with the freshly fetched list.
     * Using a transaction so the UI never briefly shows an empty list mid-swap.
     */
    suspend fun cacheComplaints(userId: String, complaints: List<Complaint>) {
        val entities = complaints.map { ComplaintEntity.fromDomain(it) }
        db.complaintDao().replaceAll(userId, entities)
    }

    /** One-shot read used as an error fallback when the network request fails. */
    suspend fun getCachedComplaints(userId: String): List<Complaint> =
        db.complaintDao().getComplaints(userId).map { it.toDomain() }

    /**
     * Returns a [Flow] that emits a new list every time Room's table changes.
     * Collect this in the ViewModel to get instant offline data on first launch
     * and automatic UI updates whenever the cache is refreshed from the network.
     */
    fun observeCachedComplaints(userId: String): Flow<List<Complaint>> =
        db.complaintDao().observeComplaints(userId).map { list -> list.map { it.toDomain() } }

    // ─── Housekeeping ──────────────────────────────────────────────────────────

    /** Wipes all local data — call on sign-out so the next user starts clean. */
    suspend fun clearAllCache() {
        db.complaintDao().clearAll()
        db.draftComplaintDao().clearDraft()
    }
}
