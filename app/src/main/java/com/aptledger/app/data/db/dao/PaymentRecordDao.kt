package com.aptledger.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aptledger.app.data.db.entity.PaymentRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentRecordDao {
    @Query("SELECT * FROM payment_records ORDER BY paidAt DESC, id DESC")
    fun observeAll(): Flow<List<PaymentRecordEntity>>

    @Query("SELECT * FROM payment_records WHERE billId = :billId ORDER BY paidAt ASC, id ASC")
    fun observeByBillId(billId: Long): Flow<List<PaymentRecordEntity>>

    @Query("SELECT * FROM payment_records ORDER BY id ASC")
    suspend fun getAll(): List<PaymentRecordEntity>

    @Query("SELECT * FROM payment_records WHERE billId = :billId ORDER BY paidAt ASC, id ASC")
    suspend fun getByBillId(billId: Long): List<PaymentRecordEntity>

    @Query("SELECT * FROM payment_records WHERE leaseId = :leaseId ORDER BY paidAt ASC, id ASC")
    suspend fun getByLeaseId(leaseId: Long): List<PaymentRecordEntity>

    @Query("SELECT * FROM payment_records WHERE paidAt >= :startMillisInclusive AND paidAt < :endMillisExclusive ORDER BY paidAt ASC, id ASC")
    suspend fun getByPaidAtRange(startMillisInclusive: Long, endMillisExclusive: Long): List<PaymentRecordEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(payment: PaymentRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(payments: List<PaymentRecordEntity>)

    @Query("DELETE FROM payment_records WHERE leaseId = :leaseId")
    suspend fun deleteByLeaseId(leaseId: Long): Int

    @Query(
        "DELETE FROM payment_records " +
            "WHERE leaseId IN (SELECT id FROM leases WHERE roomId = :roomId) " +
            "OR billId IN (SELECT id FROM bills WHERE roomId = :roomId)"
    )
    suspend fun deleteByRoomId(roomId: Long): Int

    @Query("DELETE FROM payment_records")
    suspend fun deleteAll()
}
