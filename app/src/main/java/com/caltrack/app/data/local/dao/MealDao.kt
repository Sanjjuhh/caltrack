package com.caltrack.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.caltrack.app.data.local.entity.MealEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MealDao {
    @Query("SELECT * FROM meals ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<MealEntity>>

    @Query("SELECT * FROM meals WHERE dateString = :dateString ORDER BY timestampMillis DESC")
    fun observeByDate(dateString: String): Flow<List<MealEntity>>

    @Query(
        "SELECT * FROM meals " +
            "WHERE dateString >= :startDate AND dateString <= :endDate " +
            "ORDER BY timestampMillis DESC"
    )
    fun observeBetweenDates(startDate: String, endDate: String): Flow<List<MealEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(meal: MealEntity): Long

    @Update
    suspend fun update(meal: MealEntity)

    @Delete
    suspend fun delete(meal: MealEntity)
}
