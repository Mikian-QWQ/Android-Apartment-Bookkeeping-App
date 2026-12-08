package com.aptledger.app.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.aptledger.app.domain.model.BillStatus

@Entity(
    tableName = "bills",
    foreignKeys = [
        ForeignKey(
            entity = LeaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["leaseId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = RoomEntity::class,
            parentColumns = ["id"],
            childColumns = ["roomId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = BuildingEntity::class,
            parentColumns = ["id"],
            childColumns = ["buildingId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["leaseId", "billingMonth"], unique = true, name = "idx_bills_lease_month"),
        Index(value = ["buildingId"]),
        Index(value = ["roomId"]),
        Index(value = ["billingMonth"]),
        Index(value = ["status"])
    ]
)
data class BillEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val leaseId: Long,
    val roomId: Long,
    val buildingId: Long,
    val billingMonth: String,
    val dueDate: String,
    val rentCents: Long,
    val waterCents: Long,
    val electricityCents: Long,
    val fixedMiscCents: Long,
    val fixedMiscBreakdownJson: String,
    val otherAdjustmentCents: Long = 0L,
    val totalAmountCents: Long,
    val paidAmountCents: Long = 0L,
    val status: BillStatus = BillStatus.UNPAID,
    val notes: String = "",
    val createdAt: Long,
    val updatedAt: Long
)
