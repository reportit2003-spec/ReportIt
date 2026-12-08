package com.example.reportit.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.reportit.data.model.DraftComplaint

@Entity(tableName = "draft_complaints")
data class DraftComplaintEntity(
    // Fixed id=1 so there is always exactly one draft (INSERT OR REPLACE overwrites it)
    @PrimaryKey
    val id: Int = 1,
    val title: String,
    val description: String,
    val category: String,
    val imageUri: String?,
    val latitude: Double?,
    val longitude: Double?,
    val timestamp: Long
) {
    fun toDomain(): DraftComplaint = DraftComplaint(
        title = title,
        description = description,
        category = category,
        imageUri = imageUri,
        latitude = latitude,
        longitude = longitude,
        timestamp = timestamp
    )

    companion object {
        fun fromDomain(draft: DraftComplaint): DraftComplaintEntity = DraftComplaintEntity(
            id = 1,
            title = draft.title,
            description = draft.description,
            category = draft.category,
            imageUri = draft.imageUri,
            latitude = draft.latitude,
            longitude = draft.longitude,
            timestamp = draft.timestamp
        )
    }
}
