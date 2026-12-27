package com.caltrack.app.data.repository

import com.caltrack.app.data.local.CalTrackDatabase
import com.caltrack.app.data.local.entity.MealEntity
import com.caltrack.app.data.local.entity.UserProfileEntity
import com.caltrack.app.data.local.entity.WeightEntryEntity
import com.caltrack.app.domain.DailySummary
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CalTrackRepository(database: CalTrackDatabase) {
    private val mealDao = database.mealDao()
    private val weightDao = database.weightDao()
    private val profileDao = database.profileDao()

    fun observeMeals(): Flow<List<MealEntity>> = mealDao.observeAll()
    fun observeMealsInRange(startDate: LocalDate, endDate: LocalDate): Flow<List<MealEntity>> =
        mealDao.observeBetweenDates(startDate.toString(), endDate.toString())

    fun observeDailySummaries(
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<Map<LocalDate, DailySummary>> =
        observeMealsInRange(startDate, endDate).map { meals ->
            meals.groupToDailySummaries()
        }

    fun observeWeights(): Flow<List<WeightEntryEntity>> = weightDao.observeAll()
    fun observeProfile(): Flow<UserProfileEntity?> = profileDao.observe()

    suspend fun saveMeal(meal: MealEntity) {
        mealDao.insert(meal)
    }

    suspend fun updateMeal(meal: MealEntity) {
        mealDao.update(meal)
    }

    suspend fun deleteMeal(meal: MealEntity) {
        mealDao.delete(meal)
    }

    suspend fun saveWeight(entry: WeightEntryEntity) {
        weightDao.insert(entry)
    }

    suspend fun updateWeight(entry: WeightEntryEntity) {
        weightDao.update(entry)
    }

    suspend fun deleteWeight(entry: WeightEntryEntity) {
        weightDao.delete(entry)
    }

    suspend fun saveProfile(profile: UserProfileEntity) {
        profileDao.upsert(profile)
    }

    private fun List<MealEntity>.groupToDailySummaries(): Map<LocalDate, DailySummary> {
        return mapNotNull { meal ->
            val date = runCatching { LocalDate.parse(meal.dateString) }.getOrNull()
            if (date != null) date to meal else null
        }
            .groupBy({ it.first }, { it.second })
            .mapValues { (date, dayMeals) ->
                DailySummary(
                    date = date,
                    totalCalories = dayMeals.sumOf { it.calories },
                    totalProtein = dayMeals.sumOf { it.proteinG },
                    totalCarbs = dayMeals.sumOf { it.carbsG },
                    totalFats = dayMeals.sumOf { it.fatsG },
                    mealCount = dayMeals.size
                )
            }
    }
}
