package com.autojournal.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CarDao {
    @Query("SELECT * FROM cars ORDER BY createdAtMillis ASC, id ASC")
    fun observeAll(): Flow<List<CarEntity>>

    @Query("SELECT * FROM cars ORDER BY createdAtMillis ASC, id ASC")
    suspend fun getAll(): List<CarEntity>

    @Query("SELECT COUNT(*) FROM cars")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(car: CarEntity): Long

    @Update
    suspend fun update(car: CarEntity)

    @Delete
    suspend fun delete(car: CarEntity)

    @Query("UPDATE cars SET maintenanceIntervalKm = :intervalKm WHERE id = :carId")
    suspend fun updateMaintenanceInterval(carId: Long, intervalKm: Int)

    @Query("DELETE FROM cars")
    suspend fun deleteAll()
}

@Dao
interface FuelDao {
    @Query("SELECT * FROM fuel_entries ORDER BY dateMillis DESC, odometerKm DESC, id DESC")
    fun observeAll(): Flow<List<FuelEntryEntity>>

    @Query("SELECT * FROM fuel_entries ORDER BY dateMillis DESC, odometerKm DESC, id DESC")
    suspend fun getAll(): List<FuelEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: FuelEntryEntity): Long

    @Update
    suspend fun update(entry: FuelEntryEntity)

    @Delete
    suspend fun delete(entry: FuelEntryEntity)

    @Query("DELETE FROM fuel_entries")
    suspend fun deleteAll()
}

@Dao
interface MaintenanceDao {
    @Query("SELECT * FROM maintenance_entries ORDER BY dateMillis DESC, odometerKm DESC, id DESC")
    fun observeAll(): Flow<List<MaintenanceEntryEntity>>

    @Query("SELECT * FROM maintenance_entries ORDER BY dateMillis DESC, odometerKm DESC, id DESC")
    suspend fun getAll(): List<MaintenanceEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: MaintenanceEntryEntity): Long

    @Update
    suspend fun update(entry: MaintenanceEntryEntity)

    @Delete
    suspend fun delete(entry: MaintenanceEntryEntity)

    @Query("DELETE FROM maintenance_entries")
    suspend fun deleteAll()
}
