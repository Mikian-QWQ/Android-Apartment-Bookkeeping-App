package com.aptledger.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aptledger.app.data.db.entity.MeterReadingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MeterReadingDao {
    @Query("SELECT * FROM meter_readings ORDER BY billingMonth DESC, id DESC")
    fun observeAll(): Flow<List<MeterReadingEntity>>

    @Query("SELECT * FROM meter_readings WHERE billingMonth = :billingMonth ORDER BY id ASC")
    fun observeByMonth(billingMonth: String): Flow<List<MeterReadingEntity>>

    @Query("SELECT * FROM meter_readings WHERE roomId = :roomId ORDER BY billingMonth DESC, id DESC")
    fun observeByRoomId(roomId: Long): Flow<List<MeterReadingEntity>>

    @Query("SELECT * FROM meter_readings ORDER BY id ASC")
    suspend fun getAll(): List<MeterReadingEntity>

    @Query("SELECT * FROM meter_readings WHERE id = :id")
    suspend fun getById(id: Long): MeterReadingEntity?

    @Query("SELECT * FROM meter_readings WHERE leaseId = :leaseId AND billingMonth = :billingMonth LIMIT 1")
    suspend fun getByLeaseAndMonth(leaseId: Long, billingMonth: String): MeterReadingEntity?

    @Query(
        "SELECT * FROM meter_readings " +
            "WHERE leaseId = :leaseId AND billingMonth < :billingMonth " +
            "ORDER BY billingMonth DESC LIMIT 1"
    )
    suspend fun getLatestBeforeMonth(leaseId: Long, billingMonth: String): MeterReadingEntity?

    @Query(
        "SELECT * FROM meter_readings " +
            "WHERE leaseId = :leaseId AND billingMonth > :billingMonth " +
            "ORDER BY billingMonth ASC, id ASC"
    )
    suspend fun getAfterMonth(leaseId: Long, billingMonth: String): List<MeterReadingEntity>

    @Query(
        "SELECT * FROM meter_readings " +
            "WHERE leaseId = :leaseId AND billingMonth <= :maxBillingMonth " +
            "ORDER BY billingMonth DESC, id DESC LIMIT 1"
    )
    suspend fun getLatestUpToMonth(leaseId: Long, maxBillingMonth: String): MeterReadingEntity?

    @Query("SELECT * FROM meter_readings WHERE leaseId = :leaseId ORDER BY billingMonth DESC LIMIT 1")
    suspend fun getLatestForLease(leaseId: Long): MeterReadingEntity?

    @Query("SELECT * FROM meter_readings WHERE billingMonth = :billingMonth ORDER BY id ASC")
    suspend fun getByMonth(billingMonth: String): List<MeterReadingEntity>

    @Query("SELECT * FROM meter_readings WHERE leaseId = :leaseId ORDER BY billingMonth DESC")
    suspend fun getByLeaseId(leaseId: Long): List<MeterReadingEntity>

    @Query("SELECT COUNT(*) FROM meter_readings WHERE roomId = :roomId")
    suspend fun countByRoomId(roomId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(reading: MeterReadingEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(readings: List<MeterReadingEntity>)

    @Update
    suspend fun update(reading: MeterReadingEntity)

    @Query("DELETE FROM meter_readings WHERE leaseId = :leaseId")
    suspend fun deleteByLeaseId(leaseId: Long): Int

    @Query("DELETE FROM meter_readings WHERE roomId = :roomId")
    suspend fun deleteByRoomId(roomId: Long): Int

    @Query("DELETE FROM meter_readings")
    suspend fun deleteAll()
}
