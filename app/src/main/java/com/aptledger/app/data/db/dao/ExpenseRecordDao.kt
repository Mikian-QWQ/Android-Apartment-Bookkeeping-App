package com.aptledger.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aptledger.app.data.db.entity.ExpenseRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseRecordDao {
    @Query("SELECT * FROM expense_records ORDER BY expenseDate DESC, id DESC")
    fun observeAll(): Flow<List<ExpenseRecordEntity>>

    @Query("SELECT * FROM expense_records WHERE substr(expenseDate, 1, 7) = :billingMonth ORDER BY expenseDate DESC, id DESC")
    fun observeByBillingMonth(billingMonth: String): Flow<List<ExpenseRecordEntity>>

    @Query("SELECT * FROM expense_records ORDER BY id ASC")
    suspend fun getAll(): List<ExpenseRecordEntity>

    @Query("SELECT * FROM expense_records WHERE id = :id")
    suspend fun getById(id: Long): ExpenseRecordEntity?

    @Query("SELECT * FROM expense_records WHERE substr(expenseDate, 1, 7) = :billingMonth ORDER BY expenseDate DESC, id DESC")
    suspend fun getByBillingMonth(billingMonth: String): List<ExpenseRecordEntity>

    @Query("SELECT * FROM expense_records WHERE substr(expenseDate, 1, 4) = :yearStr ORDER BY expenseDate ASC, id ASC")
    suspend fun getByYear(yearStr: String): List<ExpenseRecordEntity>

    @Query("SELECT COUNT(*) FROM expense_records WHERE buildingId = :buildingId")
    suspend fun countByBuildingId(buildingId: Long): Int

    @Query("SELECT COUNT(*) FROM expense_records WHERE roomId = :roomId")
    suspend fun countByRoomId(roomId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(expense: ExpenseRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(expenses: List<ExpenseRecordEntity>)

    @Update
    suspend fun update(expense: ExpenseRecordEntity)

    @Query("UPDATE expense_records SET roomId = NULL WHERE roomId = :roomId")
    suspend fun clearRoomReference(roomId: Long): Int

    @Query("DELETE FROM expense_records WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM expense_records")
    suspend fun deleteAll()
}
