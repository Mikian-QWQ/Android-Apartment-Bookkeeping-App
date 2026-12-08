package com.aptledger.app.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.aptledger.app.domain.model.ExpenseCategory

@Entity(
    tableName = "expense_records",
    foreignKeys = [
        ForeignKey(
            entity = BuildingEntity::class,
            parentColumns = ["id"],
            childColumns = ["buildingId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = RoomEntity::class,
            parentColumns = ["id"],
            childColumns = ["roomId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["buildingId"]),
        Index(value = ["roomId"]),
        Index(value = ["expenseDate"]),
        Index(value = ["category"])
    ]
)
data class ExpenseRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val buildingId: Long? = null,
    val roomId: Long? = null,
    val category: ExpenseCategory,
    val amountCents: Long,
    val expenseDate: String,
    val description: String = "",
    val createdAt: Long
)
