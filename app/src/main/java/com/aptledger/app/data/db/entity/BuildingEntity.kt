package com.aptledger.app.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "buildings",
    indices = [
        Index(value = ["name"], unique = true, name = "idx_buildings_name")
    ]
)
data class BuildingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val address: String = "",
    val totalFloors: Int = 1,
    val notes: String = "",
    val createdAt: Long,
    val updatedAt: Long
)
