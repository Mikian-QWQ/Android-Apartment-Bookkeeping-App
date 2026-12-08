package com.aptledger.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aptledger.app.data.db.entity.BuildingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BuildingDao {
    @Query("SELECT * FROM buildings ORDER BY name ASC, id ASC")
    fun observeAll(): Flow<List<BuildingEntity>>

    @Query("SELECT * FROM buildings ORDER BY id ASC")
    suspend fun getAll(): List<BuildingEntity>

    @Query("SELECT * FROM buildings WHERE id = :id")
    suspend fun getById(id: Long): BuildingEntity?

    @Query("SELECT * FROM buildings WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): BuildingEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(building: BuildingEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(buildings: List<BuildingEntity>)

    @Update
    suspend fun update(building: BuildingEntity)

    @Query("DELETE FROM buildings WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM buildings")
    suspend fun deleteAll()
}
