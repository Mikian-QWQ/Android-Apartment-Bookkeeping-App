package com.aptledger.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aptledger.app.data.db.entity.LeaseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LeaseDao {
    @Query("SELECT * FROM leases ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<LeaseEntity>>

    @Query("SELECT * FROM leases WHERE status = 'ACTIVE' ORDER BY id ASC")
    fun observeActiveLeases(): Flow<List<LeaseEntity>>

    @Query("SELECT * FROM leases WHERE roomId = :roomId ORDER BY startDate DESC, id DESC")
    fun observeByRoomId(roomId: Long): Flow<List<LeaseEntity>>

    @Query("SELECT * FROM leases ORDER BY id ASC")
    suspend fun getAll(): List<LeaseEntity>

    @Query("SELECT * FROM leases WHERE id = :id")
    suspend fun getById(id: Long): LeaseEntity?

    @Query("SELECT * FROM leases WHERE roomId = :roomId AND status = 'ACTIVE' LIMIT 1")
    suspend fun getActiveLeaseByRoomId(roomId: Long): LeaseEntity?

    @Query("SELECT * FROM leases WHERE status = 'ACTIVE' ORDER BY id ASC")
    suspend fun getActiveLeases(): List<LeaseEntity>

    @Query("SELECT * FROM leases WHERE roomId = :roomId ORDER BY startDate DESC, id DESC")
    suspend fun getByRoomId(roomId: Long): List<LeaseEntity>

    @Query("SELECT COUNT(*) FROM leases WHERE roomId = :roomId")
    suspend fun countByRoomId(roomId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(lease: LeaseEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(leases: List<LeaseEntity>)

    @Update
    suspend fun update(lease: LeaseEntity)

    @Query("DELETE FROM leases WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM leases WHERE roomId = :roomId")
    suspend fun deleteByRoomId(roomId: Long): Int

    @Query("DELETE FROM leases")
    suspend fun deleteAll()
}
