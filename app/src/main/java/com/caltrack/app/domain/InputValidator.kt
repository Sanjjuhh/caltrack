package com.caltrack.app.domain

object InputValidator {
    fun calories(value: Int): String? =
        if (value > 0) null else "Calories must be greater than 0"

    fun macros(protein: Int, carbs: Int, fats: Int): String? =
        if (protein >= 0 && carbs >= 0 && fats >= 0) null else "Macros cannot be negative"

    fun heightCm(value: Int): String? =
        if (value in 50..280) null else "Height must be between 50 and 280 cm"

    fun weightKg(value: Double): String? =
        if (value in 20.0..400.0) null else "Weight must be between 20 and 400 kg"

    fun calorieGoal(value: Int): String? =
        if (value in 500..10_000) null else "Calorie goal must be between 500 and 10,000 kcal"

    fun macroGoal(name: String, value: Int): String? =
        if (value in 0..1_000) null else "$name goal must be between 0 and 1,000 g"
}
