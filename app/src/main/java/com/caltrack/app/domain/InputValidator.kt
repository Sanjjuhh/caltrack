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
}
