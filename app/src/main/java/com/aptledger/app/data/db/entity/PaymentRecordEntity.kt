package com.aptledger.app.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.aptledger.app.domain.model.PaymentChannel

@Entity(
    tableName = "payment_records",
    foreignKeys = [
        ForeignKey(
            entity = BillEntity::class,
            parentColumns = ["id"],
            childColumns = ["billId"],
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
        Index(value = ["billId"]),
        Index(value = ["leaseId"]),
        Index(value = ["paidAt"])
    ]
)
data class PaymentRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val billId: Long,
    val leaseId: Long,
    val amountCents: Long,
    val channel: PaymentChannel,
    val paidAt: Long,
    val notes: String = ""
)
