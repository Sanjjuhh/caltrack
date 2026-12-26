package com.caltrack.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.caltrack.app.data.local.entity.MealEntity
import com.caltrack.app.data.local.entity.UserProfileEntity
import com.caltrack.app.data.local.entity.WeightEntryEntity
import com.caltrack.app.data.remote.GeminiFoodAnalyzer
import com.caltrack.app.data.repository.CalTrackRepository
import com.caltrack.app.domain.BiologicalSex
import com.caltrack.app.domain.BmiCalculator
import com.caltrack.app.domain.BmiCategory
import com.caltrack.app.domain.DayHistory
import com.caltrack.app.domain.InputValidator
import com.caltrack.app.domain.MealType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SnapDraft(
    val imageUri: String? = null,
    val title: String = "",
    val description: String = "",
    val mealType: MealType = defaultMealType(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val calories: Int = 0,
    val proteinG: Int = 0,
    val carbsG: Int = 0,
    val fatsG: Int = 0,
    val confidence: Double? = null,
    val analyzing: Boolean = false,
    val error: String? = null,
    val saveError: String? = null,
    val canRetry: Boolean = false
)

data class ProfileForm(
    val heightCm: String = "",
    val weightKg: String = "",
    val age: String = "",
    val sex: BiologicalSex = BiologicalSex.PreferNot,
    val error: String? = null,
    val saved: Boolean = false
)

data class CalTrackUiState(
    val todayDate: String = LocalDate.now().toString(),
    val todayMeals: List<MealEntity> = emptyList(),
    val todayCalories: Int = 0,
    val todayProtein: Int = 0,
    val todayCarbs: Int = 0,
    val todayFats: Int = 0,
    val latestWeightKg: Double? = null,
    val heightCm: Int? = null,
    val bmi: Double? = null,
    val bmiCategory: BmiCategory? = null,
    val history: List<DayHistory> = emptyList(),
    val weights: List<WeightEntryEntity> = emptyList(),
    val weekWeightChangeKg: Double? = null,
    val expandedDates: Set<String> = emptySet(),
    val showWeightDialog: Boolean = false,
    val weightDialogValue: String = "",
    val weightDialogError: String? = null,
    val snap: SnapDraft = SnapDraft(),
    val profileForm: ProfileForm = ProfileForm(),
    val profile: UserProfileEntity? = null
)

private fun defaultMealType(): MealType {
    val hour = java.time.LocalTime.now().hour
    return when (hour) {
        in 5..10 -> MealType.Breakfast
        in 11..15 -> MealType.Lunch
        in 16..21 -> MealType.Dinner
        else -> MealType.Snack
    }
}

class CalTrackViewModel(
    private val repository: CalTrackRepository,
    private val analyzer: GeminiFoodAnalyzer = GeminiFoodAnalyzer()
) : ViewModel() {

    private val zone = ZoneId.systemDefault()
    private val expandedDates = MutableStateFlow<Set<String>>(emptySet())
    private val snap = MutableStateFlow(SnapDraft())
    private val profileForm = MutableStateFlow(ProfileForm())
    private val weightDialog = MutableStateFlow(Triple(false, "", null as String?))
    private var profileHydrated = false
    private var lastImageBytes: ByteArray? = null

    private data class StoreSlice(
        val meals: List<MealEntity>,
        val weights: List<WeightEntryEntity>,
        val profile: UserProfileEntity?
    )

    init {
        viewModelScope.launch {
            repository.observeProfile().collect { profile ->
                if (!profileHydrated && profile != null) {
                    profileHydrated = true
                    profileForm.value = ProfileForm(
                        heightCm = profile.heightCm.toString(),
                        weightKg = formatWeight(profile.weightKg),
                        age = if (profile.age > 0) profile.age.toString() else "",
                        sex = BiologicalSex.fromStorage(profile.biologicalSex)
                    )
                }
            }
        }
    }

    val uiState: StateFlow<CalTrackUiState> = combine(
        combine(
            repository.observeMeals(),
            repository.observeWeights(),
            repository.observeProfile()
        ) { meals, weights, profile -> StoreSlice(meals, weights, profile) },
        expandedDates,
        snap,
        profileForm,
        weightDialog
    ) { store, expanded, snapDraft, form, dialog ->
        val meals = store.meals
        val weights = store.weights
        val profile = store.profile

        val today = LocalDate.now(zone).toString()
        val todayMeals = meals.filter { it.dateString == today }
        val latestWeight = weights.firstOrNull()?.weightKg ?: profile?.weightKg
        val height = profile?.heightCm
        val bmi = if (latestWeight != null && height != null) {
            BmiCalculator.calculate(latestWeight, height)
        } else null

        val mealsByDate = meals.groupBy { it.dateString }
        val weightsByDate = weights.groupBy { it.dateString }
            .mapValues { (_, list) -> list.maxBy { it.timestampMillis } }
        val dates = (mealsByDate.keys + weightsByDate.keys).sortedDescending()
        val history = dates.map { date ->
            val dayMeals = mealsByDate[date].orEmpty()
            val w = weightsByDate[date]?.weightKg
            val dayBmi = if (w != null && height != null) BmiCalculator.calculate(w, height) else null
            DayHistory(
                dateString = date,
                meals = dayMeals.sortedByDescending { it.timestampMillis },
                calories = dayMeals.sumOf { it.calories },
                proteinG = dayMeals.sumOf { it.proteinG },
                carbsG = dayMeals.sumOf { it.carbsG },
                fatsG = dayMeals.sumOf { it.fatsG },
                weightKg = w,
                bmi = dayBmi
            )
        }

        val weekChange = weekOverWeek(weights)

        CalTrackUiState(
            todayDate = today,
            todayMeals = todayMeals.sortedByDescending { it.timestampMillis },
            todayCalories = todayMeals.sumOf { it.calories },
            todayProtein = todayMeals.sumOf { it.proteinG },
            todayCarbs = todayMeals.sumOf { it.carbsG },
            todayFats = todayMeals.sumOf { it.fatsG },
            latestWeightKg = latestWeight,
            heightCm = height,
            bmi = bmi,
            bmiCategory = bmi?.let { BmiCategory.from(it) },
            history = history,
            weights = weights.sortedBy { it.timestampMillis },
            weekWeightChangeKg = weekChange,
            expandedDates = expanded,
            showWeightDialog = dialog.first,
            weightDialogValue = dialog.second,
            weightDialogError = dialog.third,
            snap = snapDraft,
            profileForm = form,
            profile = profile
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalTrackUiState())

    fun toggleHistoryDay(dateString: String) {
        expandedDates.update { current ->
            if (dateString in current) current - dateString else current + dateString
        }
    }

    fun openWeightDialog() {
        val latest = uiState.value.latestWeightKg?.let { formatWeight(it) } ?: ""
        weightDialog.value = Triple(true, latest, null)
    }

    fun closeWeightDialog() {
        weightDialog.value = Triple(false, "", null)
    }

    fun updateWeightDialogValue(value: String) {
        weightDialog.update { it.copy(second = value, third = null) }
    }

    fun confirmWeightLog() {
        val parsed = weightDialog.value.second.replace(',', '.').toDoubleOrNull()
        val error = if (parsed == null) "Enter a valid weight" else InputValidator.weightKg(parsed)
        if (error != null || parsed == null) {
            weightDialog.update { it.copy(third = error ?: "Enter a valid weight") }
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            repository.saveWeight(
                WeightEntryEntity(
                    dateString = dateString(now),
                    timestampMillis = now,
                    weightKg = parsed
                )
            )
            val existing = uiState.value.profile
            if (existing != null) {
                repository.saveProfile(existing.copy(weightKg = parsed))
            }
            closeWeightDialog()
        }
    }

    fun updateSnapTitle(value: String) = snap.update { it.copy(title = value, description = value) }
    fun updateSnapMealType(type: MealType) = snap.update { it.copy(mealType = type) }
    fun updateSnapTime(millis: Long) = snap.update { it.copy(timestampMillis = millis) }
    fun updateSnapCalories(value: Int) = snap.update { it.copy(calories = value.coerceAtLeast(0), saveError = null) }
    fun updateSnapProtein(value: Int) = snap.update { it.copy(proteinG = value.coerceAtLeast(0), saveError = null) }
    fun updateSnapCarbs(value: Int) = snap.update { it.copy(carbsG = value.coerceAtLeast(0), saveError = null) }
    fun updateSnapFats(value: Int) = snap.update { it.copy(fatsG = value.coerceAtLeast(0), saveError = null) }

    fun resetSnap() {
        lastImageBytes = null
        snap.value = SnapDraft()
    }

    fun onImageError(message: String) {
        lastImageBytes = null
        snap.update { it.copy(analyzing = false, error = message, canRetry = false) }
    }

    fun retryAnalysis() {
        val uri = snap.value.imageUri ?: return
        val bytes = lastImageBytes ?: return
        analyzeImage(uri, bytes)
    }

    fun analyzeImage(uri: String, jpegBytes: ByteArray) {
        if (jpegBytes.isEmpty()) {
            lastImageBytes = null
            snap.value = SnapDraft(
                imageUri = uri,
                mealType = defaultMealType(),
                timestampMillis = System.currentTimeMillis(),
                analyzing = false,
                error = "Could not read that image",
                canRetry = false
            )
            return
        }
        lastImageBytes = jpegBytes
        snap.value = SnapDraft(
            imageUri = uri,
            mealType = defaultMealType(),
            timestampMillis = System.currentTimeMillis(),
            analyzing = true,
            canRetry = true
        )
        viewModelScope.launch {
            try {
                val estimate = analyzer.analyze(jpegBytes)
                snap.update {
                    it.copy(
                        analyzing = false,
                        title = estimate.description.ifBlank { estimate.title },
                        description = estimate.description.ifBlank { estimate.title },
                        calories = estimate.calories.coerceAtLeast(0),
                        proteinG = estimate.proteinG.coerceAtLeast(0),
                        carbsG = estimate.carbsG.coerceAtLeast(0),
                        fatsG = estimate.fatsG.coerceAtLeast(0),
                        confidence = estimate.confidence,
                        error = null,
                        canRetry = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                snap.update {
                    it.copy(
                        analyzing = false,
                        error = t.message ?: "Could not analyze this photo. Please try again.",
                        canRetry = lastImageBytes != null
                    )
                }
            }
        }
    }

    fun saveSnap(onSaved: () -> Unit) {
        val draft = snap.value
        val calorieError = InputValidator.calories(draft.calories)
        val macroError = InputValidator.macros(draft.proteinG, draft.carbsG, draft.fatsG)
        val error = calorieError ?: macroError
        if (error != null) {
            snap.update { it.copy(saveError = error) }
            return
        }
        viewModelScope.launch {
            repository.saveMeal(
                MealEntity(
                    dateString = dateString(draft.timestampMillis),
                    timestampMillis = draft.timestampMillis,
                    title = draft.title.ifBlank { "Logged meal" },
                    mealType = draft.mealType.label,
                    calories = draft.calories,
                    proteinG = draft.proteinG,
                    carbsG = draft.carbsG,
                    fatsG = draft.fatsG,
                    imageUri = draft.imageUri
                )
            )
            resetSnap()
            onSaved()
        }
    }

    fun updateProfileHeight(value: String) = profileForm.update { it.copy(heightCm = value, error = null, saved = false) }
    fun updateProfileWeight(value: String) = profileForm.update { it.copy(weightKg = value, error = null, saved = false) }
    fun updateProfileAge(value: String) = profileForm.update { it.copy(age = value, error = null, saved = false) }
    fun updateProfileSex(sex: BiologicalSex) = profileForm.update { it.copy(sex = sex, saved = false) }

    fun saveProfile() {
        val form = profileForm.value
        val height = form.heightCm.toIntOrNull()
        val weight = form.weightKg.replace(',', '.').toDoubleOrNull()
        val age = form.age.toIntOrNull() ?: 0
        val heightError = if (height == null) "Enter height in cm" else InputValidator.heightCm(height)
        val weightError = if (weight == null) "Enter weight in kg" else InputValidator.weightKg(weight)
        val error = heightError ?: weightError
        if (error != null || height == null || weight == null) {
            profileForm.update { it.copy(error = error ?: "Check your profile values") }
            return
        }
        viewModelScope.launch {
            repository.saveProfile(
                UserProfileEntity(
                    heightCm = height,
                    weightKg = weight,
                    age = age,
                    biologicalSex = form.sex.storage
                )
            )
            val now = System.currentTimeMillis()
            repository.saveWeight(
                WeightEntryEntity(
                    dateString = dateString(now),
                    timestampMillis = now,
                    weightKg = weight
                )
            )
            profileForm.update { it.copy(saved = true, error = null) }
        }
    }

    private fun dateString(millis: Long): String {
        return Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().toString()
    }

    private fun weekOverWeek(weights: List<WeightEntryEntity>): Double? {
        val latest = weights.maxByOrNull { it.timestampMillis } ?: return null
        val latestDate = Instant.ofEpochMilli(latest.timestampMillis).atZone(zone).toLocalDate()
        val target = latestDate.minusDays(7)
        val prior = weights
            .filter { Instant.ofEpochMilli(it.timestampMillis).atZone(zone).toLocalDate() <= target }
            .maxByOrNull { it.timestampMillis }
            ?: return null
        return latest.weightKg - prior.weightKg
    }

    private fun formatWeight(value: Double): String {
        return if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
    }

    companion object {
        val displayDateFormatter: DateTimeFormatter =
            DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.US)
        val shortDateFormatter: DateTimeFormatter =
            DateTimeFormatter.ofPattern("MMM d", Locale.US)
        val chartDateFormatter: DateTimeFormatter =
            DateTimeFormatter.ofPattern("MMM d", Locale.US)
        val timeFormatter: DateTimeFormatter =
            DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    }
}

class CalTrackViewModelFactory(
    private val repository: CalTrackRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return CalTrackViewModel(repository) as T
    }
}
