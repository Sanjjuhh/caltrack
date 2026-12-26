package com.caltrack.app.data.repository

import com.caltrack.app.data.local.CalTrackDatabase
import com.caltrack.app.data.local.entity.MealEntity
import com.caltrack.app.data.local.entity.UserProfileEntity
import com.caltrack.app.data.local.entity.WeightEntryEntity
import kotlinx.coroutines.flow.Flow

class CalTrackRepository(database: CalTrackDatabase) {
    private val mealDao = database.mealDao()
    private val weightDao = database.weightDao()
    private val profileDao = database.profileDao()

    fun observeMeals(): Flow<List<MealEntity>> = mealDao.observeAll()
    fun observeWeights(): Flow<List<WeightEntryEntity>> = weightDao.observeAll()
    fun observeProfile(): Flow<UserProfileEntity?> = profileDao.observe()

    suspend fun saveMeal(meal: MealEntity) {
        mealDao.insert(meal)
    }

    suspend fun saveWeight(entry: WeightEntryEntity) {
        weightDao.insert(entry)
    }

    suspend fun saveProfile(profile: UserProfileEntity) {
        profileDao.upsert(profile)
    }
}
