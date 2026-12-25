package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_circuits")
data class SavedCircuitEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val jsonPayload: String,
    val nodeCount: Int,
    val wireCount: Int,
    val updatedAt: Long
)
