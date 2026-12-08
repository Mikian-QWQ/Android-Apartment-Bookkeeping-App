package com.aptledger.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aptledger.app.data.db.entity.RoomEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoomDao {
    @Query("SELECT * FROM rooms ORDER BY buildingId ASC, floor ASC, roomNumber ASC, id ASC")
    fun observeAll(): Flow<List<RoomEntity>>

    @Query("SELECT * FROM rooms WHERE buildingId = :buildingId ORDER BY floor ASC, roomNumber ASC, id ASC")
    fun observeByBuilding(buildingId: Long): Flow<List<RoomEntity>>

    @Query("SELECT * FROM rooms ORDER BY id ASC")
    suspend fun getAll(): List<RoomEntity>

    @Query("SELECT * FROM rooms WHERE id = :id")
    suspend fun getById(id: Long): RoomEntity?

    @Query("SELECT * FROM rooms WHERE buildingId = :buildingId ORDER BY floor ASC, roomNumber ASC, id ASC")
    suspend fun getByBuildingId(buildingId: Long): List<RoomEntity>

    @Query("SELECT * FROM rooms WHERE buildingId = :buildingId AND roomNumber = :roomNumber LIMIT 1")
    suspend fun getByBuildingAndNumber(buildingId: Long, roomNumber: String): RoomEntity?

    @Query("SELECT COUNT(*) FROM rooms WHERE buildingId = :buildingId")
    suspend fun countByBuildingId(buildingId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(room: RoomEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(rooms: List<RoomEntity>)

    @Update
    suspend fun update(room: RoomEntity)

    @Query("DELETE FROM rooms WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM rooms")
    suspend fun deleteAll()
}
