package com.aptledger.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.aptledger.app.domain.model.LeaseStatus

@Entity(
    tableName = "leases",
    foreignKeys = [
        ForeignKey(
            entity = RoomEntity::class,
            parentColumns = ["id"],
            childColumns = ["roomId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["roomId"]),
        Index(value = ["status"])
    ]
)
data class LeaseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val roomId: Long,
    val tenantName: String,
    val tenantPhone: String,
    @ColumnInfo(defaultValue = "")
    val tenantIdCard: String = "",
    val startDate: String,
    val endDate: String,
    val paymentCycleMonths: Int = 1,
    val monthlyRentDay: Int = 1,
    val initialWaterHundredths: Long = 0L,
    val initialElectricityHundredths: Long = 0L,
    val monthlyRentCents: Long,
    val depositCents: Long,
    val status: LeaseStatus = LeaseStatus.ACTIVE,
    val checkoutDate: String? = null,
    val checkoutWaterHundredths: Long? = null,
    val checkoutElectricityHundredths: Long? = null,
    val checkoutWaterFeeCents: Long? = null,
    val checkoutElectricityFeeCents: Long? = null,
    val checkoutUnpaidBillsCents: Long? = null,
    val checkoutDeductionCents: Long? = null,
    val checkoutDeductionNotes: String? = null,
    val depositRefundCents: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
)
