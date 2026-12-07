package com.example.gpic.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "photos")
data class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uri: String,
    val displayPath: String,
    val capturedAt: Long,
    val latitude: Double?,
    val longitude: Double?,
    val sizeBytes: Long
)
