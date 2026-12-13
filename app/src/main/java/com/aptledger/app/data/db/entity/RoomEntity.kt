package com.aptledger.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "rooms",
    foreignKeys = [
        ForeignKey(
            entity = BuildingEntity::class,
            parentColumns = ["id"],
            childColumns = ["buildingId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["buildingId", "roomNumber"], unique = true, name = "idx_rooms_building_number"),
        Index(value = ["buildingId"])
    ]
)
data class RoomEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val buildingId: Long,
    val roomNumber: String,
    val floor: Int = 1,
    val standardMonthlyRentCents: Long,
    val defaultDepositCents: Long,
    val waterUnitPriceCents: Long,
    val electricityUnitPriceCents: Long,
    val internetFeeCents: Long = 0L,
    val trashFeeCents: Long = 0L,
    val propertyFeeCents: Long = 0L,
    val sharedFeeCents: Long = 0L,
    val otherFixedFeeCents: Long = 0L,
    val notes: String = "",
    @ColumnInfo(defaultValue = "0")
    val isArchived: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)
