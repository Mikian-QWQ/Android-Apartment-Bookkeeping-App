package com.aptledger.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aptledger.app.data.db.entity.BillEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BillDao {
    @Query("SELECT * FROM bills ORDER BY billingMonth DESC, id DESC")
    fun observeAll(): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE billingMonth = :billingMonth ORDER BY id DESC")
    fun observeByMonth(billingMonth: String): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE roomId = :roomId ORDER BY billingMonth DESC, id DESC")
    fun observeByRoomId(roomId: Long): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills ORDER BY id ASC")
    suspend fun getAll(): List<BillEntity>

    @Query("SELECT * FROM bills WHERE id = :id")
    suspend fun getById(id: Long): BillEntity?

    @Query("SELECT * FROM bills WHERE leaseId = :leaseId AND billingMonth = :billingMonth LIMIT 1")
    suspend fun getByLeaseAndMonth(leaseId: Long, billingMonth: String): BillEntity?

    @Query("SELECT * FROM bills WHERE billingMonth = :billingMonth ORDER BY id ASC")
    suspend fun getByMonth(billingMonth: String): List<BillEntity>

    @Query("SELECT * FROM bills WHERE leaseId = :leaseId ORDER BY billingMonth DESC, id DESC")
    suspend fun getByLeaseId(leaseId: Long): List<BillEntity>

    @Query("SELECT * FROM bills WHERE leaseId = :leaseId AND status != 'PAID' ORDER BY billingMonth ASC, id ASC")
    suspend fun getUnpaidOrPartialByLeaseId(leaseId: Long): List<BillEntity>

    @Query(
        "SELECT * FROM bills " +
            "WHERE leaseId = :leaseId AND status != 'PAID' AND billingMonth <= :maxBillingMonth " +
            "ORDER BY billingMonth ASC, id ASC"
    )
    suspend fun getUnpaidOrPartialUpToMonthByLeaseId(leaseId: Long, maxBillingMonth: String): List<BillEntity>

    @Query(
        "SELECT * FROM bills " +
            "WHERE leaseId = :leaseId AND billingMonth > :billingMonth " +
            "ORDER BY billingMonth ASC, id ASC"
    )
    suspend fun getAfterMonthByLeaseId(leaseId: Long, billingMonth: String): List<BillEntity>

    @Query("SELECT * FROM bills WHERE status != 'PAID' ORDER BY dueDate ASC, id ASC")
    suspend fun getAllUnpaidOrPartial(): List<BillEntity>

    @Query("SELECT COUNT(*) FROM bills WHERE roomId = :roomId")
    suspend fun countByRoomId(roomId: Long): Int

    @Query("SELECT COUNT(*) FROM bills WHERE buildingId = :buildingId")
    suspend fun countByBuildingId(buildingId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(bill: BillEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(bills: List<BillEntity>)

    @Update
    suspend fun update(bill: BillEntity)

    @Query("DELETE FROM bills WHERE leaseId = :leaseId")
    suspend fun deleteByLeaseId(leaseId: Long): Int

    @Query("DELETE FROM bills WHERE roomId = :roomId")
    suspend fun deleteByRoomId(roomId: Long): Int

    @Query("DELETE FROM bills")
    suspend fun deleteAll()
}
