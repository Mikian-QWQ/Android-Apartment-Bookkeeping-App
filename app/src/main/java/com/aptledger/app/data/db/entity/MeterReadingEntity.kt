package com.aptledger.app.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "meter_readings",
    foreignKeys = [
        ForeignKey(
            entity = RoomEntity::class,
            parentColumns = ["id"],
            childColumns = ["roomId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = LeaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["leaseId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["leaseId", "billingMonth"], unique = true, name = "idx_meter_lease_month"),
        Index(value = ["roomId"]),
        Index(value = ["billingMonth"])
    ]
)
data class MeterReadingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val roomId: Long,
    val leaseId: Long,
    val billingMonth: String,
    val prevWaterHundredths: Long,
    val currWaterHundredths: Long,
    val waterUsageHundredths: Long,
    val waterUnitPriceCents: Long,
    val waterFeeCents: Long,
    val prevElectricityHundredths: Long,
    val currElectricityHundredths: Long,
    val electricityUsageHundredths: Long,
    val electricityUnitPriceCents: Long,
    val electricityFeeCents: Long,
    val isWaterMeterReset: Boolean = false,
    val isElectricityMeterReset: Boolean = false,
    val recordedAt: Long
)
