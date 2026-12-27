package com.caltrack.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val heightCm: Int,
    val weightKg: Double,
    val age: Int,
    val biologicalSex: String,
    val dailyCalorieGoal: Int = DEFAULT_CALORIE_GOAL,
    val dailyProteinGoalG: Int = DEFAULT_PROTEIN_GOAL_G,
    val dailyCarbsGoalG: Int = DEFAULT_CARBS_GOAL_G,
    val dailyFatsGoalG: Int = DEFAULT_FATS_GOAL_G
) {
    companion object {
        const val DEFAULT_CALORIE_GOAL = 2000
        const val DEFAULT_PROTEIN_GOAL_G = 150
        const val DEFAULT_CARBS_GOAL_G = 200
        const val DEFAULT_FATS_GOAL_G = 65
    }
}
