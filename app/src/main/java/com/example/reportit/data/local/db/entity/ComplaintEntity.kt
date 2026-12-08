package com.example.reportit.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.reportit.data.model.Complaint

@Entity(tableName = "cached_complaints")
data class ComplaintEntity(
    @PrimaryKey
    val id: String,
    val userId: String,
    val title: String,
    val description: String,
    val category: String,
    val status: String,
    val imageUrl: String?,
    val locationLatitude: Double?,
    val locationLongitude: Double?,
    val createdAt: String,
    val updatedAt: String,
    val cachedAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): Complaint = Complaint(
        id = id,
        user_id = userId,
        title = title,
        description = description,
        category = category,
        status = status,
        image_url = imageUrl,
        location_latitude = locationLatitude,
        location_longitude = locationLongitude,
        created_at = createdAt,
        updated_at = updatedAt
    )

    companion object {
        fun fromDomain(complaint: Complaint): ComplaintEntity = ComplaintEntity(
            id = complaint.id,
            userId = complaint.user_id,
            title = complaint.title,
            description = complaint.description,
            category = complaint.category,
            status = complaint.status,
            imageUrl = complaint.image_url,
            locationLatitude = complaint.location_latitude,
            locationLongitude = complaint.location_longitude,
            createdAt = complaint.created_at,
            updatedAt = complaint.updated_at
        )
    }
}
