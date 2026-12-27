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
import com.caltrack.app.domain.DailySummary
import com.caltrack.app.domain.DayHistory
import com.caltrack.app.domain.HistoryViewMode
import com.caltrack.app.domain.InputValidator
import com.caltrack.app.domain.MealType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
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
    val calorieGoal: String = UserProfileEntity.DEFAULT_CALORIE_GOAL.toString(),
    val proteinGoalG: String = UserProfileEntity.DEFAULT_PROTEIN_GOAL_G.toString(),
    val carbsGoalG: String = UserProfileEntity.DEFAULT_CARBS_GOAL_G.toString(),
    val fatsGoalG: String = UserProfileEntity.DEFAULT_FATS_GOAL_G.toString(),
    val error: String? = null,
    val saved: Boolean = false
)

data class AddMealDraft(
    val title: String = "",
    val mealType: MealType = defaultMealType(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val calories: String = "",
    val proteinG: String = "",
    val carbsG: String = "",
    val fatsG: String = "",
    val estimating: Boolean = false,
    val estimateError: String? = null,
    val error: String? = null
)

data class EditMealDraft(
    val meal: MealEntity,
    val title: String,
    val mealType: MealType,
    val calories: String,
    val proteinG: String,
    val carbsG: String,
    val fatsG: String,
    val error: String? = null
)

data class EditWeightDraft(
    val entry: WeightEntryEntity,
    val weightText: String,
    val error: String? = null
)

sealed interface DeleteTarget {
    val title: String
    val message: String

    data class Meal(val meal: MealEntity) : DeleteTarget {
        override val title: String = "Delete meal?"
        override val message: String = "Remove \"${meal.title}\" (${meal.calories} kcal) from your history?"
    }

    data class Weight(
        val entry: WeightEntryEntity,
        val formattedDateTime: String
    ) : DeleteTarget {
        override val title: String = "Delete weight log?"
        override val message: String =
            "Remove ${String.format(Locale.US, "%.1f", entry.weightKg)} kg logged on $formattedDateTime?"
    }
}

data class CalTrackUiState(
    val todayDate: String = LocalDate.now().toString(),
    val todayMeals: List<MealEntity> = emptyList(),
    val favoriteMeals: List<MealEntity> = emptyList(),
    val todayCalories: Int = 0,
    val todayProtein: Int = 0,
    val todayCarbs: Int = 0,
    val todayFats: Int = 0,
    val calorieGoal: Int = UserProfileEntity.DEFAULT_CALORIE_GOAL,
    val proteinGoalG: Int = UserProfileEntity.DEFAULT_PROTEIN_GOAL_G,
    val carbsGoalG: Int = UserProfileEntity.DEFAULT_CARBS_GOAL_G,
    val fatsGoalG: Int = UserProfileEntity.DEFAULT_FATS_GOAL_G,
    val latestWeightKg: Double? = null,
    val heightCm: Int? = null,
    val bmi: Double? = null,
    val bmiCategory: BmiCategory? = null,
    val history: List<DayHistory> = emptyList(),
    val weights: List<WeightEntryEntity> = emptyList(),
    val weekWeightChangeKg: Double? = null,
    val expandedDates: Set<String> = emptySet(),
    val historyViewMode: HistoryViewMode = HistoryViewMode.Day,
    val selectedWeekStart: LocalDate = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
    val selectedMonth: YearMonth = YearMonth.now(),
    val selectedReportDate: LocalDate = LocalDate.now(),
    val weekSummaries: Map<LocalDate, DailySummary> = emptyMap(),
    val monthSummaries: Map<LocalDate, DailySummary> = emptyMap(),
    val selectedReportDayMeals: List<MealEntity> = emptyList(),
    val showWeightDialog: Boolean = false,
    val weightDialogValue: String = "",
    val weightDialogError: String? = null,
    val editMealDraft: EditMealDraft? = null,
    val addMealDraft: AddMealDraft? = null,
    val editWeightDraft: EditWeightDraft? = null,
    val deleteTarget: DeleteTarget? = null,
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

@OptIn(ExperimentalCoroutinesApi::class)
class CalTrackViewModel(
    private val repository: CalTrackRepository,
    private val analyzer: GeminiFoodAnalyzer = GeminiFoodAnalyzer()
) : ViewModel() {

    private val zone = ZoneId.systemDefault()
    private val expandedDates = MutableStateFlow<Set<String>>(emptySet())
    private val historyViewMode = MutableStateFlow(HistoryViewMode.Day)
    private val selectedWeekStart = MutableStateFlow(
        LocalDate.now(zone).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    )
    private val selectedMonth = MutableStateFlow(YearMonth.now(zone))
    private val selectedReportDate = MutableStateFlow(LocalDate.now(zone))
    private val snap = MutableStateFlow(SnapDraft())
    private val profileForm = MutableStateFlow(ProfileForm())
    private val dialogs = MutableStateFlow(DialogState())
    private var profileHydrated = false
    private var lastImageBytes: ByteArray? = null
    private var analysisJob: Job? = null
    private var textEstimateJob: Job? = null

    val weekSummaries: StateFlow<Map<LocalDate, DailySummary>> = selectedWeekStart
        .flatMapLatest { weekStart ->
            repository.observeDailySummaries(weekStart, weekStart.plusDays(6))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val monthSummaries: StateFlow<Map<LocalDate, DailySummary>> = selectedMonth
        .flatMapLatest { month ->
            repository.observeDailySummaries(month.atDay(1), month.atEndOfMonth())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val selectedReportDayMeals = selectedReportDate
        .flatMapLatest { date ->
            repository.observeMealsInRange(date, date)
        }

    private data class ReportSlice(
        val mode: HistoryViewMode,
        val weekStart: LocalDate,
        val month: YearMonth,
        val selectedDate: LocalDate,
        val weekSummaries: Map<LocalDate, DailySummary>,
        val monthSummaries: Map<LocalDate, DailySummary>,
        val selectedDayMeals: List<MealEntity>
    )

    private data class DialogState(
        val showWeightDialog: Boolean = false,
        val weightDialogValue: String = "",
        val weightDialogError: String? = null,
        val editMealDraft: EditMealDraft? = null,
        val addMealDraft: AddMealDraft? = null,
        val editWeightDraft: EditWeightDraft? = null,
        val deleteTarget: DeleteTarget? = null
    )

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
                        sex = BiologicalSex.fromStorage(profile.biologicalSex),
                        calorieGoal = profile.dailyCalorieGoal.toString(),
                        proteinGoalG = profile.dailyProteinGoalG.toString(),
                        carbsGoalG = profile.dailyCarbsGoalG.toString(),
                        fatsGoalG = profile.dailyFatsGoalG.toString()
                    )
                }
            }
        }
    }

    private val reportSlice = combine(
        combine(
            historyViewMode,
            selectedWeekStart,
            selectedMonth,
            selectedReportDate
        ) { mode, weekStart, month, selectedDate ->
            ReportSelection(mode, weekStart, month, selectedDate)
        },
        weekSummaries,
        monthSummaries,
        selectedReportDayMeals
    ) { selection, weekMap, monthMap, dayMeals ->
        ReportSlice(
            mode = selection.mode,
            weekStart = selection.weekStart,
            month = selection.month,
            selectedDate = selection.selectedDate,
            weekSummaries = weekMap,
            monthSummaries = monthMap,
            selectedDayMeals = dayMeals
        )
    }

    private data class ReportSelection(
        val mode: HistoryViewMode,
        val weekStart: LocalDate,
        val month: YearMonth,
        val selectedDate: LocalDate
    )

    val uiState: StateFlow<CalTrackUiState> = combine(
        combine(
            repository.observeMeals(),
            repository.observeWeights(),
            repository.observeProfile()
        ) { meals, weights, profile -> StoreSlice(meals, weights, profile) },
        combine(expandedDates, reportSlice) { expanded, report -> expanded to report },
        snap,
        profileForm,
        dialogs
    ) { store, expandedAndReport, snapDraft, form, dialog ->
        val expanded = expandedAndReport.first
        val report = expandedAndReport.second
        val meals = store.meals
        val weights = store.weights
        val profile = store.profile

        val today = LocalDate.now(zone).toString()
        val todayMeals = meals.filter { it.dateString == today }
        val favoriteMeals = meals
            .filter { it.isFavorite }
            .distinctBy {
                listOf(
                    it.title.trim().lowercase(Locale.US),
                    it.calories,
                    it.proteinG,
                    it.carbsG,
                    it.fatsG
                )
            }
        val latestWeight = weights.firstOrNull()?.weightKg ?: profile?.weightKg
        val height = profile?.heightCm
        val bmi = if (latestWeight != null && height != null) {
            BmiCalculator.calculate(latestWeight, height)
        } else null

        val mealsByDate = meals.groupBy { it.dateString }
        val weightsByDateList = weights.groupBy { it.dateString }
        val weightsByDate = weightsByDateList
            .mapValues { (_, list) -> list.maxBy { it.timestampMillis } }
        val dates = (mealsByDate.keys + weightsByDate.keys).sortedDescending()
        val history = dates.map { date ->
            val dayMeals = mealsByDate[date].orEmpty()
            val dayWeights = weightsByDateList[date].orEmpty().sortedByDescending { it.timestampMillis }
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
                bmi = dayBmi,
                weightEntries = dayWeights
            )
        }

        val weekChange = weekOverWeek(weights)

        CalTrackUiState(
            todayDate = today,
            todayMeals = todayMeals.sortedByDescending { it.timestampMillis },
            favoriteMeals = favoriteMeals,
            todayCalories = todayMeals.sumOf { it.calories },
            todayProtein = todayMeals.sumOf { it.proteinG },
            todayCarbs = todayMeals.sumOf { it.carbsG },
            todayFats = todayMeals.sumOf { it.fatsG },
            calorieGoal = profile?.dailyCalorieGoal ?: UserProfileEntity.DEFAULT_CALORIE_GOAL,
            proteinGoalG = profile?.dailyProteinGoalG ?: UserProfileEntity.DEFAULT_PROTEIN_GOAL_G,
            carbsGoalG = profile?.dailyCarbsGoalG ?: UserProfileEntity.DEFAULT_CARBS_GOAL_G,
            fatsGoalG = profile?.dailyFatsGoalG ?: UserProfileEntity.DEFAULT_FATS_GOAL_G,
            latestWeightKg = latestWeight,
            heightCm = height,
            bmi = bmi,
            bmiCategory = bmi?.let { BmiCategory.from(it) },
            history = history,
            weights = weights.sortedBy { it.timestampMillis },
            weekWeightChangeKg = weekChange,
            expandedDates = expanded,
            historyViewMode = report.mode,
            selectedWeekStart = report.weekStart,
            selectedMonth = report.month,
            selectedReportDate = report.selectedDate,
            weekSummaries = report.weekSummaries,
            monthSummaries = report.monthSummaries,
            selectedReportDayMeals = report.selectedDayMeals,
            showWeightDialog = dialog.showWeightDialog,
            weightDialogValue = dialog.weightDialogValue,
            weightDialogError = dialog.weightDialogError,
            editMealDraft = dialog.editMealDraft,
            addMealDraft = dialog.addMealDraft,
            editWeightDraft = dialog.editWeightDraft,
            deleteTarget = dialog.deleteTarget,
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

    fun setHistoryViewMode(mode: HistoryViewMode) {
        historyViewMode.value = mode
        val currentSelected = selectedReportDate.value
        when (mode) {
            HistoryViewMode.Week -> {
                val weekStart = selectedWeekStart.value
                val weekEnd = weekStart.plusDays(6)
                if (currentSelected.isBefore(weekStart) || currentSelected.isAfter(weekEnd)) {
                    val today = LocalDate.now(zone)
                    selectedReportDate.value = if (!today.isBefore(weekStart) && !today.isAfter(weekEnd)) {
                        today
                    } else {
                        weekStart
                    }
                }
            }
            HistoryViewMode.Month -> {
                val month = selectedMonth.value
                if (YearMonth.from(currentSelected) != month) {
                    val today = LocalDate.now(zone)
                    selectedReportDate.value = if (YearMonth.from(today) == month) {
                        today
                    } else {
                        month.atDay(1)
                    }
                }
            }
            HistoryViewMode.Day -> Unit
        }
    }

    fun shiftWeek(weeks: Long) {
        val nextStart = selectedWeekStart.value.plusWeeks(weeks)
        selectedWeekStart.value = nextStart
        val nextEnd = nextStart.plusDays(6)
        val today = LocalDate.now(zone)
        selectedReportDate.value = if (!today.isBefore(nextStart) && !today.isAfter(nextEnd)) {
            today
        } else {
            nextStart
        }
    }

    fun shiftMonth(months: Long) {
        val nextMonth = selectedMonth.value.plusMonths(months)
        selectedMonth.value = nextMonth
        val today = LocalDate.now(zone)
        selectedReportDate.value = if (YearMonth.from(today) == nextMonth) {
            today
        } else {
            nextMonth.atDay(1)
        }
    }

    fun selectReportDate(date: LocalDate) {
        selectedReportDate.value = date
        if (historyViewMode.value == HistoryViewMode.Week) {
            selectedWeekStart.value = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        } else if (historyViewMode.value == HistoryViewMode.Month) {
            selectedMonth.value = YearMonth.from(date)
        }
    }

    fun openWeightDialog() {
        val latest = uiState.value.latestWeightKg?.let { formatWeight(it) } ?: ""
        dialogs.update {
            it.copy(showWeightDialog = true, weightDialogValue = latest, weightDialogError = null)
        }
    }

    fun closeWeightDialog() {
        dialogs.update {
            it.copy(showWeightDialog = false, weightDialogValue = "", weightDialogError = null)
        }
    }

    fun updateWeightDialogValue(value: String) {
        dialogs.update { it.copy(weightDialogValue = value, weightDialogError = null) }
    }

    fun confirmWeightLog() {
        val parsed = dialogs.value.weightDialogValue.replace(',', '.').toDoubleOrNull()
        val error = if (parsed == null) "Enter a valid weight" else InputValidator.weightKg(parsed)
        if (error != null || parsed == null) {
            dialogs.update { it.copy(weightDialogError = error ?: "Enter a valid weight") }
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

    fun openAddMeal() {
        textEstimateJob?.cancel()
        textEstimateJob = null
        dialogs.update {
            it.copy(
                addMealDraft = AddMealDraft(
                    mealType = defaultMealType(),
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun closeAddMeal() {
        textEstimateJob?.cancel()
        textEstimateJob = null
        dialogs.update { it.copy(addMealDraft = null) }
    }

    fun updateAddMealTitle(value: String) {
        dialogs.update { state ->
            state.copy(
                addMealDraft = state.addMealDraft?.copy(
                    title = value,
                    estimateError = null,
                    error = null
                )
            )
        }
    }

    fun estimateAddMealFromText() {
        val draft = dialogs.value.addMealDraft ?: return
        val description = draft.title.trim()
        if (description.isEmpty()) {
            dialogs.update { state ->
                state.copy(
                    addMealDraft = state.addMealDraft?.copy(
                        estimateError = "Enter a meal description to estimate."
                    )
                )
            }
            return
        }

        textEstimateJob?.cancel()
        dialogs.update { state ->
            state.copy(
                addMealDraft = state.addMealDraft?.copy(
                    estimating = true,
                    estimateError = null,
                    error = null
                )
            )
        }

        textEstimateJob = viewModelScope.launch {
            try {
                val estimate = analyzer.analyzeMealFromText(description)
                dialogs.update { state ->
                    val current = state.addMealDraft ?: return@update state
                    state.copy(
                        addMealDraft = current.copy(
                            title = current.title.ifBlank { estimate.title },
                            calories = estimate.calories.coerceAtLeast(0).toString(),
                            proteinG = estimate.proteinG.coerceAtLeast(0).toString(),
                            carbsG = estimate.carbsG.coerceAtLeast(0).toString(),
                            fatsG = estimate.fatsG.coerceAtLeast(0).toString(),
                            estimating = false,
                            estimateError = null,
                            error = null
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                dialogs.update { state ->
                    state.copy(
                        addMealDraft = state.addMealDraft?.copy(
                            estimating = false,
                            estimateError = t.message
                                ?: "Could not estimate this meal. Please enter values manually."
                        )
                    )
                }
            }
        }
    }

    fun updateAddMealType(type: MealType) {
        dialogs.update { state ->
            state.copy(addMealDraft = state.addMealDraft?.copy(mealType = type, error = null))
        }
    }

    fun updateAddMealDate(selectedDateMillis: Long) {
        dialogs.update { state ->
            val draft = state.addMealDraft ?: return@update state
            val selectedDate = Instant.ofEpochMilli(selectedDateMillis).atZone(zone).toLocalDate()
            val currentTime = Instant.ofEpochMilli(draft.timestampMillis).atZone(zone).toLocalTime()
            val merged = selectedDate.atTime(currentTime).atZone(zone).toInstant().toEpochMilli()
            state.copy(addMealDraft = draft.copy(timestampMillis = merged, error = null))
        }
    }

    fun updateAddMealCalories(value: String) {
        dialogs.update { state ->
            state.copy(
                addMealDraft = state.addMealDraft?.copy(
                    calories = value.filter { ch -> ch.isDigit() },
                    error = null
                )
            )
        }
    }

    fun updateAddMealProtein(value: String) {
        dialogs.update { state ->
            state.copy(
                addMealDraft = state.addMealDraft?.copy(
                    proteinG = value.filter { ch -> ch.isDigit() },
                    error = null
                )
            )
        }
    }

    fun updateAddMealCarbs(value: String) {
        dialogs.update { state ->
            state.copy(
                addMealDraft = state.addMealDraft?.copy(
                    carbsG = value.filter { ch -> ch.isDigit() },
                    error = null
                )
            )
        }
    }

    fun updateAddMealFats(value: String) {
        dialogs.update { state ->
            state.copy(
                addMealDraft = state.addMealDraft?.copy(
                    fatsG = value.filter { ch -> ch.isDigit() },
                    error = null
                )
            )
        }
    }

    fun saveAddedMeal() {
        val draft = dialogs.value.addMealDraft ?: return
        val calories = draft.calories.toIntOrNull()
        val protein = if (draft.proteinG.isBlank()) 0 else draft.proteinG.toIntOrNull()
        val carbs = if (draft.carbsG.isBlank()) 0 else draft.carbsG.toIntOrNull()
        val fats = if (draft.fatsG.isBlank()) 0 else draft.fatsG.toIntOrNull()

        val error = when {
            calories == null -> "Enter calories to add"
            protein == null || carbs == null || fats == null -> "Enter valid macro values"
            else -> InputValidator.calories(calories) ?: InputValidator.macros(protein, carbs, fats)
        }
        if (error != null || calories == null || protein == null || carbs == null || fats == null) {
            dialogs.update { state ->
                state.copy(addMealDraft = state.addMealDraft?.copy(error = error ?: "Check meal values"))
            }
            return
        }

        textEstimateJob?.cancel()
        textEstimateJob = null
        viewModelScope.launch {
            repository.saveMeal(
                MealEntity(
                    dateString = dateString(draft.timestampMillis),
                    timestampMillis = draft.timestampMillis,
                    title = draft.title.trim().ifBlank { draft.mealType.label },
                    mealType = draft.mealType.label,
                    calories = calories,
                    proteinG = protein,
                    carbsG = carbs,
                    fatsG = fats,
                    imageUri = null
                )
            )
            closeAddMeal()
        }
    }

    fun openEditMeal(meal: MealEntity) {
        dialogs.update {
            it.copy(
                editMealDraft = EditMealDraft(
                    meal = meal,
                    title = meal.title,
                    mealType = MealType.fromLabel(meal.mealType),
                    calories = meal.calories.toString(),
                    proteinG = meal.proteinG.toString(),
                    carbsG = meal.carbsG.toString(),
                    fatsG = meal.fatsG.toString()
                )
            )
        }
    }

    fun closeEditMeal() {
        dialogs.update { it.copy(editMealDraft = null) }
    }

    fun updateEditMealTitle(value: String) {
        dialogs.update { state ->
            state.copy(editMealDraft = state.editMealDraft?.copy(title = value, error = null))
        }
    }

    fun updateEditMealType(type: MealType) {
        dialogs.update { state ->
            state.copy(editMealDraft = state.editMealDraft?.copy(mealType = type, error = null))
        }
    }

    fun updateEditMealCalories(value: String) {
        dialogs.update { state ->
            state.copy(
                editMealDraft = state.editMealDraft?.copy(
                    calories = value.filter { ch -> ch.isDigit() },
                    error = null
                )
            )
        }
    }

    fun updateEditMealProtein(value: String) {
        dialogs.update { state ->
            state.copy(
                editMealDraft = state.editMealDraft?.copy(
                    proteinG = value.filter { ch -> ch.isDigit() },
                    error = null
                )
            )
        }
    }

    fun updateEditMealCarbs(value: String) {
        dialogs.update { state ->
            state.copy(
                editMealDraft = state.editMealDraft?.copy(
                    carbsG = value.filter { ch -> ch.isDigit() },
                    error = null
                )
            )
        }
    }

    fun updateEditMealFats(value: String) {
        dialogs.update { state ->
            state.copy(
                editMealDraft = state.editMealDraft?.copy(
                    fatsG = value.filter { ch -> ch.isDigit() },
                    error = null
                )
            )
        }
    }

    fun saveEditedMeal() {
        val draft = dialogs.value.editMealDraft ?: return
        val calories = draft.calories.toIntOrNull()
        val protein = if (draft.proteinG.isBlank()) 0 else draft.proteinG.toIntOrNull()
        val carbs = if (draft.carbsG.isBlank()) 0 else draft.carbsG.toIntOrNull()
        val fats = if (draft.fatsG.isBlank()) 0 else draft.fatsG.toIntOrNull()

        val error = when {
            calories == null -> "Enter valid calories"
            protein == null || carbs == null || fats == null -> "Enter valid macro values"
            else -> InputValidator.calories(calories) ?: InputValidator.macros(protein, carbs, fats)
        }
        if (error != null || calories == null || protein == null || carbs == null || fats == null) {
            dialogs.update { state ->
                state.copy(editMealDraft = state.editMealDraft?.copy(error = error ?: "Check meal values"))
            }
            return
        }

        viewModelScope.launch {
            repository.updateMeal(
                draft.meal.copy(
                    title = draft.title.trim().ifBlank { "Logged meal" },
                    mealType = draft.mealType.label,
                    calories = calories,
                    proteinG = protein,
                    carbsG = carbs,
                    fatsG = fats
                )
            )
            closeEditMeal()
        }
    }

    fun openEditWeight(entry: WeightEntryEntity) {
        dialogs.update {
            it.copy(
                editWeightDraft = EditWeightDraft(
                    entry = entry,
                    weightText = formatWeight(entry.weightKg)
                )
            )
        }
    }

    fun closeEditWeight() {
        dialogs.update { it.copy(editWeightDraft = null) }
    }

    fun updateEditWeightValue(value: String) {
        dialogs.update { state ->
            state.copy(editWeightDraft = state.editWeightDraft?.copy(weightText = value, error = null))
        }
    }

    fun saveEditedWeight() {
        val draft = dialogs.value.editWeightDraft ?: return
        val parsed = draft.weightText.replace(',', '.').toDoubleOrNull()
        val error = if (parsed == null) "Enter a valid weight" else InputValidator.weightKg(parsed)
        if (error != null || parsed == null) {
            dialogs.update { state ->
                state.copy(editWeightDraft = state.editWeightDraft?.copy(error = error ?: "Enter a valid weight"))
            }
            return
        }

        viewModelScope.launch {
            repository.updateWeight(draft.entry.copy(weightKg = parsed))
            val currentLatest = uiState.value.weights.maxByOrNull { it.timestampMillis }
            val existingProfile = uiState.value.profile
            if (existingProfile != null && currentLatest?.id == draft.entry.id) {
                repository.saveProfile(existingProfile.copy(weightKg = parsed))
            }
            closeEditWeight()
        }
    }

    fun toggleFavorite(meal: MealEntity) {
        viewModelScope.launch {
            repository.updateMeal(meal.copy(isFavorite = !meal.isFavorite))
        }
    }

    fun repeatMeal(meal: MealEntity, onRepeated: (String) -> Unit = {}) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            repository.saveMeal(
                MealEntity(
                    id = 0,
                    dateString = dateString(now),
                    timestampMillis = now,
                    title = meal.title,
                    mealType = meal.mealType,
                    calories = meal.calories,
                    proteinG = meal.proteinG,
                    carbsG = meal.carbsG,
                    fatsG = meal.fatsG,
                    imageUri = meal.imageUri,
                    isFavorite = false
                )
            )
            onRepeated("Added \"${meal.title}\" (${meal.calories} kcal) to today")
        }
    }

    fun requestDeleteMeal(meal: MealEntity) {
        dialogs.update { it.copy(deleteTarget = DeleteTarget.Meal(meal)) }
    }

    fun requestDeleteWeight(entry: WeightEntryEntity) {
        val zoned = Instant.ofEpochMilli(entry.timestampMillis).atZone(zone)
        val formatted = "${zoned.toLocalDate().format(shortDateFormatter)}, ${zoned.toLocalTime().format(timeFormatter)}"
        dialogs.update { it.copy(deleteTarget = DeleteTarget.Weight(entry, formatted)) }
    }

    fun dismissDeleteConfirmation() {
        dialogs.update { it.copy(deleteTarget = null) }
    }

    fun confirmDelete() {
        val target = dialogs.value.deleteTarget ?: return
        viewModelScope.launch {
            when (target) {
                is DeleteTarget.Meal -> {
                    repository.deleteMeal(target.meal)
                    dialogs.update { state ->
                        state.copy(
                            deleteTarget = null,
                            editMealDraft = state.editMealDraft?.takeUnless { it.meal.id == target.meal.id }
                        )
                    }
                }
                is DeleteTarget.Weight -> {
                    repository.deleteWeight(target.entry)
                    val remainingLatest = uiState.value.weights
                        .filter { it.id != target.entry.id }
                        .maxByOrNull { it.timestampMillis }
                    val existingProfile = uiState.value.profile
                    if (existingProfile != null && remainingLatest != null) {
                        val wasLatest = uiState.value.weights.maxByOrNull { it.timestampMillis }?.id == target.entry.id
                        if (wasLatest) {
                            repository.saveProfile(existingProfile.copy(weightKg = remainingLatest.weightKg))
                        }
                    }
                    dialogs.update { state ->
                        state.copy(
                            deleteTarget = null,
                            editWeightDraft = state.editWeightDraft?.takeUnless { it.entry.id == target.entry.id }
                        )
                    }
                }
            }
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
        analysisJob?.cancel()
        analysisJob = null
        lastImageBytes = null
        snap.value = SnapDraft()
    }

    fun prepareImageAnalysis(previewUri: String) {
        analysisJob?.cancel()
        analysisJob = null
        lastImageBytes = null
        snap.value = SnapDraft(
            imageUri = previewUri,
            mealType = defaultMealType(),
            timestampMillis = System.currentTimeMillis(),
            analyzing = true,
            canRetry = false
        )
    }

    fun onImageError(message: String) {
        analysisJob?.cancel()
        analysisJob = null
        lastImageBytes = null
        snap.update { it.copy(analyzing = false, error = message, canRetry = false) }
    }

    fun retryAnalysis() {
        val uri = snap.value.imageUri ?: return
        val bytes = lastImageBytes ?: return
        analyzeImage(uri, bytes)
    }

    fun analyzeImage(uri: String, jpegBytes: ByteArray) {
        analysisJob?.cancel()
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
        analysisJob = viewModelScope.launch {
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
        textEstimateJob?.cancel()
        textEstimateJob = null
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
    fun updateProfileCalorieGoal(value: String) = profileForm.update {
        it.copy(calorieGoal = value.filter { ch -> ch.isDigit() }, error = null, saved = false)
    }
    fun updateProfileProteinGoal(value: String) = profileForm.update {
        it.copy(proteinGoalG = value.filter { ch -> ch.isDigit() }, error = null, saved = false)
    }
    fun updateProfileCarbsGoal(value: String) = profileForm.update {
        it.copy(carbsGoalG = value.filter { ch -> ch.isDigit() }, error = null, saved = false)
    }
    fun updateProfileFatsGoal(value: String) = profileForm.update {
        it.copy(fatsGoalG = value.filter { ch -> ch.isDigit() }, error = null, saved = false)
    }

    fun saveProfile() {
        val form = profileForm.value
        val height = form.heightCm.toIntOrNull()
        val weight = form.weightKg.replace(',', '.').toDoubleOrNull()
        val age = form.age.toIntOrNull() ?: 0
        val calorieGoal = form.calorieGoal.toIntOrNull()
        val proteinGoal = form.proteinGoalG.toIntOrNull()
        val carbsGoal = form.carbsGoalG.toIntOrNull()
        val fatsGoal = form.fatsGoalG.toIntOrNull()

        val heightError = if (height == null) "Enter height in cm" else InputValidator.heightCm(height)
        val weightError = if (weight == null) "Enter weight in kg" else InputValidator.weightKg(weight)
        val calorieGoalError = if (calorieGoal == null) {
            "Enter a daily calorie goal"
        } else {
            InputValidator.calorieGoal(calorieGoal)
        }
        val proteinGoalError = if (proteinGoal == null) {
            "Enter a daily protein goal"
        } else {
            InputValidator.macroGoal("Protein", proteinGoal)
        }
        val carbsGoalError = if (carbsGoal == null) {
            "Enter a daily carbs goal"
        } else {
            InputValidator.macroGoal("Carbs", carbsGoal)
        }
        val fatsGoalError = if (fatsGoal == null) {
            "Enter a daily fat goal"
        } else {
            InputValidator.macroGoal("Fat", fatsGoal)
        }

        val error = heightError
            ?: weightError
            ?: calorieGoalError
            ?: proteinGoalError
            ?: carbsGoalError
            ?: fatsGoalError

        if (
            error != null ||
            height == null ||
            weight == null ||
            calorieGoal == null ||
            proteinGoal == null ||
            carbsGoal == null ||
            fatsGoal == null
        ) {
            profileForm.update { it.copy(error = error ?: "Check your profile values") }
            return
        }
        viewModelScope.launch {
            repository.saveProfile(
                UserProfileEntity(
                    heightCm = height,
                    weightKg = weight,
                    age = age,
                    biologicalSex = form.sex.storage,
                    dailyCalorieGoal = calorieGoal,
                    dailyProteinGoalG = proteinGoal,
                    dailyCarbsGoalG = carbsGoal,
                    dailyFatsGoalG = fatsGoal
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
        val fullDateFormatter: DateTimeFormatter =
            DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", Locale.US)
        val shortDateFormatter: DateTimeFormatter =
            DateTimeFormatter.ofPattern("MMM d", Locale.US)
        val shortDateYearFormatter: DateTimeFormatter =
            DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
        val monthYearFormatter: DateTimeFormatter =
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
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
