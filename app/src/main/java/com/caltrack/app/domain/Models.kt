package com.caltrack.app.domain

import java.time.LocalDate

enum class HistoryViewMode(val label: String) {
    Day("Day"),
    Week("Week"),
    Month("Month")
}

data class DailySummary(
    val date: LocalDate,
    val totalCalories: Int,
    val totalProtein: Int,
    val totalCarbs: Int,
    val totalFats: Int,
    val mealCount: Int
)

enum class MealType(val label: String) {
    Breakfast("Breakfast"),
    Lunch("Lunch"),
    Dinner("Dinner"),
    Snack("Snack");

    companion object {
        fun fromLabel(value: String): MealType {
            return entries.firstOrNull { it.label.equals(value, ignoreCase = true) } ?: Snack
        }
    }
}

enum class BiologicalSex(val label: String, val storage: String) {
    Male("Male", "male"),
    Female("Female", "female"),
    PreferNot("Prefer not", "unspecified");

    companion object {
        fun fromStorage(value: String?): BiologicalSex {
            return entries.firstOrNull { it.storage.equals(value, ignoreCase = true) } ?: PreferNot
        }
    }
}

enum class BmiCategory(val label: String, val rangeLabel: String) {
    Underweight("Underweight", "< 18.5"),
    Normal("Normal Weight", "18.5 – 24.9"),
    Overweight("Overweight", "25.0 – 29.9"),
    Obese("Obese", "≥ 30.0");

    companion object {
        fun from(bmi: Double): BmiCategory {
            return when {
                bmi < 18.5 -> Underweight
                bmi < 25.0 -> Normal
                bmi < 30.0 -> Overweight
                else -> Obese
            }
        }
    }
}

data class DayHistory(
    val dateString: String,
    val meals: List<com.caltrack.app.data.local.entity.MealEntity>,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatsG: Int,
    val weightKg: Double?,
    val bmi: Double?,
    val weightEntries: List<com.caltrack.app.data.local.entity.WeightEntryEntity> = emptyList()
)

data class FoodEstimate(
    val title: String,
    val description: String,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatsG: Int,
    val confidence: Double?
)

object BmiCalculator {
    fun calculate(weightKg: Double, heightCm: Int): Double? {
        if (heightCm <= 0) return null
        val meters = heightCm / 100.0
        return weightKg / (meters * meters)
    }
}
