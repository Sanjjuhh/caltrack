package com.caltrack.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.caltrack.app.data.local.entity.MealEntity
import com.caltrack.app.data.local.entity.WeightEntryEntity
import com.caltrack.app.domain.DailySummary
import com.caltrack.app.domain.DayHistory
import com.caltrack.app.domain.HistoryViewMode
import com.caltrack.app.ui.CalTrackUiState
import com.caltrack.app.ui.CalTrackViewModel
import com.caltrack.app.ui.components.AppHeader
import com.caltrack.app.ui.components.CalTrackCard
import com.caltrack.app.ui.components.MacroPills
import com.caltrack.app.ui.components.SectionLabel
import com.caltrack.app.ui.components.formatInt
import com.caltrack.app.ui.theme.CarbsColor
import com.caltrack.app.ui.theme.CardSurface
import com.caltrack.app.ui.theme.ChipBackground
import com.caltrack.app.ui.theme.GreenPrimary
import com.caltrack.app.ui.theme.HistoryLine
import com.caltrack.app.ui.theme.ObeseRed
import com.caltrack.app.ui.theme.OfflineGreenBg
import com.caltrack.app.ui.theme.OfflineGreenText
import com.caltrack.app.ui.theme.ProteinColor
import com.caltrack.app.ui.theme.TextMuted
import com.caltrack.app.ui.theme.TextPrimary
import com.caltrack.app.ui.theme.TextSecondary
import com.caltrack.app.ui.theme.UnderweightBlue
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HistoryScreen(
    state: CalTrackUiState,
    onViewModeChange: (HistoryViewMode) -> Unit,
    onShiftWeek: (Long) -> Unit,
    onShiftMonth: (Long) -> Unit,
    onSelectReportDate: (LocalDate) -> Unit,
    onToggleDay: (String) -> Unit,
    onLogWeight: () -> Unit,
    onRepeatMeal: (MealEntity) -> Unit,
    onToggleFavorite: (MealEntity) -> Unit,
    onEditMeal: (MealEntity) -> Unit,
    onDeleteMeal: (MealEntity) -> Unit,
    onEditWeight: (WeightEntryEntity) -> Unit,
    onDeleteWeight: (WeightEntryEntity) -> Unit
) {
    val todayDate = parseLocalDateOrNull(state.todayDate) ?: LocalDate.now()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
    ) {
        item {
            AppHeader(subtitle = "History")
            Spacer(Modifier.height(16.dp))
            HistoryModeToggle(
                selectedMode = state.historyViewMode,
                onModeSelected = onViewModeChange
            )
            Spacer(Modifier.height(16.dp))
        }

        when (state.historyViewMode) {
            HistoryViewMode.Day -> {
                item {
                    CalTrackCard {
                        SectionLabel("Weight progress")
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                            Column {
                                Text(
                                    state.latestWeightKg?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("kg current", color = TextSecondary, fontSize = 12.sp)
                            }
                            Spacer(Modifier.weight(1f))
                            state.weekWeightChangeKg?.let { change ->
                                val label = if (change > 0) {
                                    "+${String.format(Locale.US, "%.1f", change)}"
                                } else {
                                    String.format(Locale.US, "%.1f", change)
                                }
                                Text(
                                    "$label kg this week",
                                    color = if (change <= 0) GreenPrimary else Color(0xFFEA580C),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        WeightChart(state)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onLogWeight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("+  Log Today's Weight", fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text("Daily Logged History", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))
                }

                if (state.history.isEmpty()) {
                    item {
                        Text(
                            "No history yet. Log a meal or weight to get started.",
                            color = TextSecondary
                        )
                    }
                } else {
                    items(state.history, key = { it.dateString }) { day ->
                        DayCard(
                            day = day,
                            today = todayDate,
                            expanded = day.dateString in state.expandedDates,
                            onToggle = { onToggleDay(day.dateString) },
                            onRepeatMeal = onRepeatMeal,
                            onToggleFavorite = onToggleFavorite,
                            onEditMeal = onEditMeal,
                            onDeleteMeal = onDeleteMeal,
                            onEditWeight = onEditWeight,
                            onDeleteWeight = onDeleteWeight
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }

            HistoryViewMode.Week -> {
                item {
                    WeekReportSection(
                        weekStart = state.selectedWeekStart,
                        today = todayDate,
                        selectedDate = state.selectedReportDate,
                        summaries = state.weekSummaries,
                        calorieGoal = state.calorieGoal,
                        onPrevWeek = { onShiftWeek(-1) },
                        onNextWeek = { onShiftWeek(1) },
                        onSelectDate = onSelectReportDate
                    )
                    Spacer(Modifier.height(14.dp))
                    SelectedDayReportCard(
                        date = state.selectedReportDate,
                        today = todayDate,
                        summary = state.weekSummaries[state.selectedReportDate],
                        meals = state.selectedReportDayMeals,
                        calorieGoal = state.calorieGoal,
                        onRepeatMeal = onRepeatMeal,
                        onToggleFavorite = onToggleFavorite,
                        onEditMeal = onEditMeal,
                        onDeleteMeal = onDeleteMeal
                    )
                }
            }

            HistoryViewMode.Month -> {
                item {
                    MonthReportSection(
                        month = state.selectedMonth,
                        today = todayDate,
                        selectedDate = state.selectedReportDate,
                        summaries = state.monthSummaries,
                        calorieGoal = state.calorieGoal,
                        onPrevMonth = { onShiftMonth(-1) },
                        onNextMonth = { onShiftMonth(1) },
                        onSelectDate = onSelectReportDate
                    )
                    Spacer(Modifier.height(14.dp))
                    SelectedDayReportCard(
                        date = state.selectedReportDate,
                        today = todayDate,
                        summary = state.monthSummaries[state.selectedReportDate],
                        meals = state.selectedReportDayMeals,
                        calorieGoal = state.calorieGoal,
                        onRepeatMeal = onRepeatMeal,
                        onToggleFavorite = onToggleFavorite,
                        onEditMeal = onEditMeal,
                        onDeleteMeal = onDeleteMeal
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = OfflineGreenText,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Stored on device · SQLite database · ${state.history.sumOf { it.meals.size } + state.weights.size} entries",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun HistoryModeToggle(
    selectedMode: HistoryViewMode,
    onModeSelected: (HistoryViewMode) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ChipBackground,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HistoryViewMode.entries.forEach { mode ->
                val selected = mode == selectedMode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onModeSelected(mode) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) CardSurface else Color.Transparent,
                    shadowElevation = if (selected) 2.dp else 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) GreenPrimary else TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodNavigatorCard(
    title: String,
    subtitle: String?,
    prevDescription: String,
    nextDescription: String,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    CalTrackCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrev,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(ChipBackground)
            ) {
                Icon(
                    Icons.Outlined.ChevronLeft,
                    contentDescription = prevDescription,
                    tint = TextPrimary
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
            IconButton(
                onClick = onNext,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(ChipBackground)
            ) {
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = nextDescription,
                    tint = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun WeekReportSection(
    weekStart: LocalDate,
    today: LocalDate,
    selectedDate: LocalDate,
    summaries: Map<LocalDate, DailySummary>,
    calorieGoal: Int,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onSelectDate: (LocalDate) -> Unit
) {
    val weekDays = (0L..6L).map { weekStart.plusDays(it) }
    val weekEnd = weekDays.last()
    val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val rangeLabel = formatWeekRange(weekStart, weekEnd)
    val subtitle = when (weekStart) {
        currentWeekStart -> "This week"
        currentWeekStart.minusWeeks(1) -> "Last week"
        else -> "${weekStart.year}"
    }

    val loggedSummaries = weekDays.mapNotNull { summaries[it] }.filter { it.mealCount > 0 }
    val loggedDays = loggedSummaries.size
    val avgCalories = if (loggedDays > 0) {
        (loggedSummaries.sumOf { it.totalCalories }.toDouble() / loggedDays).roundToInt()
    } else 0
    val avgProtein = if (loggedDays > 0) {
        (loggedSummaries.sumOf { it.totalProtein }.toDouble() / loggedDays).roundToInt()
    } else 0

    Column {
        PeriodNavigatorCard(
            title = rangeLabel,
            subtitle = subtitle,
            prevDescription = "Previous week",
            nextDescription = "Next week",
            onPrev = onPrevWeek,
            onNext = onNextWeek
        )
        Spacer(Modifier.height(12.dp))
        CalTrackCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionLabel("7-day summary")
                if (calorieGoal > 0) {
                    Text(
                        text = "Goal ${formatInt(calorieGoal)} kcal",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryStatTile(
                    label = "Avg kcal",
                    value = formatInt(avgCalories),
                    accent = GreenPrimary,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatTile(
                    label = "Avg protein",
                    value = "${avgProtein}g",
                    accent = ProteinColor,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatTile(
                    label = "Days logged",
                    value = "$loggedDays / 7",
                    accent = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(16.dp))
            WeeklyCalorieBarChart(
                weekDays = weekDays,
                selectedDate = selectedDate,
                today = today,
                summaries = summaries,
                calorieGoal = calorieGoal,
                onSelectDate = onSelectDate
            )
            if (loggedDays == 0) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "No meals logged this week yet. Tap any day to inspect it.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ChipBackground)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(label, color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            color = accent,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WeeklyCalorieBarChart(
    weekDays: List<LocalDate>,
    selectedDate: LocalDate,
    today: LocalDate,
    summaries: Map<LocalDate, DailySummary>,
    calorieGoal: Int,
    onSelectDate: (LocalDate) -> Unit
) {
    val maxDayCalories = weekDays.maxOfOrNull { summaries[it]?.totalCalories ?: 0 } ?: 0
    val chartMax = maxOf(
        maxDayCalories,
        if (calorieGoal > 0) calorieGoal else 0,
        1
    ).toFloat()

    val trackColor = ChipBackground
    val guideColor = TextMuted.copy(alpha = 0.45f)
    val selectedBg = OfflineGreenBg

    Column(modifier = Modifier.fillMaxWidth()) {
        // Compact calorie labels above bars
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            weekDays.forEach { day ->
                val cals = summaries[day]?.totalCalories ?: 0
                val isSelected = day == selectedDate
                Text(
                    text = if (cals > 0) formatCompactCalories(cals) else "–",
                    color = if (isSelected && cals > 0) TextPrimary else TextMuted,
                    fontSize = 10.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectDate(day) }
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(trackColor.copy(alpha = 0.5f))
                .pointerInput(weekDays) {
                    detectTapGestures { offset ->
                        val hPad = 8.dp.toPx()
                        val usable = (size.width.toFloat() - hPad * 2f).coerceAtLeast(1f)
                        val slotWidth = usable / weekDays.size.coerceAtLeast(1)
                        val index = ((offset.x - hPad) / slotWidth)
                            .toInt()
                            .coerceIn(0, weekDays.lastIndex)
                        onSelectDate(weekDays[index])
                    }
                }
        ) {
            val horizontalPadding = 8.dp.toPx()
            val topPadding = 14.dp.toPx()
            val bottomPadding = 12.dp.toPx()
            val usableWidth = (size.width - horizontalPadding * 2).coerceAtLeast(1f)
            val usableHeight = (size.height - topPadding - bottomPadding).coerceAtLeast(1f)
            val slotWidth = usableWidth / weekDays.size
            val barWidth = (slotWidth * 0.56f).coerceAtLeast(10f)
            val baselineY = size.height - bottomPadding

            // Highlight selected day column
            val selectedIndex = weekDays.indexOf(selectedDate)
            if (selectedIndex >= 0) {
                val colLeft = horizontalPadding + selectedIndex * slotWidth
                drawRoundRect(
                    color = selectedBg,
                    topLeft = Offset(colLeft + 2.dp.toPx(), 4.dp.toPx()),
                    size = Size(slotWidth - 4.dp.toPx(), size.height - 8.dp.toPx()),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                )
            }

            // Target line
            if (calorieGoal > 0) {
                val goalY = baselineY - (calorieGoal / chartMax).coerceIn(0f, 1f) * usableHeight
                drawLine(
                    color = guideColor,
                    start = Offset(horizontalPadding, goalY),
                    end = Offset(size.width - horizontalPadding, goalY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }

            // Draw 7 rounded bars
            weekDays.forEachIndexed { index, day ->
                val summary = summaries[day]
                val calories = summary?.totalCalories ?: 0
                val isSelected = day == selectedDate
                val slotCenterX = horizontalPadding + index * slotWidth + slotWidth / 2f
                val left = slotCenterX - barWidth / 2f

                if (calories > 0) {
                    val ratio = (calories / chartMax).coerceIn(0.05f, 1f)
                    val barHeight = ratio * usableHeight
                    val baseColor = goalComparisonColor(calories, calorieGoal)
                    val fillColor = if (isSelected) baseColor else baseColor.copy(alpha = 0.45f)
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(left, baselineY - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                } else {
                    // Subtle empty baseline tick
                    val tickHeight = 4.dp.toPx()
                    drawRoundRect(
                        color = if (isSelected) GreenPrimary.copy(alpha = 0.4f) else TextMuted.copy(alpha = 0.25f),
                        topLeft = Offset(left, baselineY - tickHeight),
                        size = Size(barWidth, tickHeight),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        // Day labels (Mon–Sun) + date numbers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            weekDays.forEach { day ->
                val isSelected = day == selectedDate
                val isToday = day == today
                val initial = day.dayOfWeek.name.first().toString()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) OfflineGreenBg else Color.Transparent)
                        .clickable { onSelectDate(day) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = initial,
                        color = if (isSelected) GreenPrimary else TextMuted,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                    )
                    Text(
                        text = day.dayOfMonth.toString(),
                        color = when {
                            isSelected -> GreenPrimary
                            isToday -> TextPrimary
                            else -> TextSecondary
                        },
                        fontSize = 11.sp,
                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthReportSection(
    month: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate,
    summaries: Map<LocalDate, DailySummary>,
    calorieGoal: Int,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit
) {
    val firstOfMonth = month.atDay(1)
    val leadingEmpty = firstOfMonth.dayOfWeek.value - 1 // Monday = 1 -> 0 leading slots
    val daysInMonth = month.lengthOfMonth()
    val totalSlots = leadingEmpty + daysInMonth
    val trailingEmpty = (7 - (totalSlots % 7)) % 7
    val calendarCells: List<LocalDate?> = buildList {
        repeat(leadingEmpty) { add(null) }
        for (day in 1..daysInMonth) {
            add(month.atDay(day))
        }
        repeat(trailingEmpty) { add(null) }
    }
    val weeks = calendarCells.chunked(7)

    val loggedDays = summaries.values.filter { it.mealCount > 0 }
    val monthAvgCalories = if (loggedDays.isNotEmpty()) {
        (loggedDays.sumOf { it.totalCalories }.toDouble() / loggedDays.size).roundToInt()
    } else 0

    Column {
        PeriodNavigatorCard(
            title = month.format(CalTrackViewModel.monthYearFormatter),
            subtitle = if (loggedDays.isEmpty()) {
                "No logged meals yet"
            } else {
                "${loggedDays.size} / $daysInMonth days logged · Avg ${formatInt(monthAvgCalories)} kcal"
            },
            prevDescription = "Previous month",
            nextDescription = "Next month",
            onPrev = onPrevMonth,
            onNext = onNextMonth
        )
        Spacer(Modifier.height(12.dp))
        CalTrackCard {
            // Weekday headers Mon–Sun
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                weeks.forEach { weekRow ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weekRow.forEach { date ->
                            if (date == null) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                )
                            } else {
                                val summary = summaries[date]
                                val hasMeals = (summary?.mealCount ?: 0) > 0
                                val isSelected = date == selectedDate
                                val isToday = date == today
                                CalendarDayCell(
                                    date = date,
                                    calories = summary?.totalCalories ?: 0,
                                    hasMeals = hasMeals,
                                    calorieGoal = calorieGoal,
                                    isSelected = isSelected,
                                    isToday = isToday,
                                    onClick = { onSelectDate(date) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(color = UnderweightBlue, label = "Partial")
                Spacer(Modifier.width(12.dp))
                LegendDot(color = GreenPrimary, label = "On target")
                Spacer(Modifier.width(12.dp))
                LegendDot(color = CarbsColor, label = "Slightly over")
                Spacer(Modifier.width(12.dp))
                LegendDot(color = ObeseRed, label = "Over")
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    calories: Int,
    hasMeals: Boolean,
    calorieGoal: Int,
    isSelected: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isSelected -> OfflineGreenBg
        hasMeals -> ChipBackground.copy(alpha = 0.7f)
        else -> Color.Transparent
    }
    val borderColor = when {
        isSelected -> GreenPrimary
        isToday -> GreenPrimary.copy(alpha = 0.5f)
        else -> Color.Transparent
    }
    val shape = RoundedCornerShape(10.dp)

    Column(
        modifier = modifier
            .height(50.dp)
            .clip(shape)
            .background(bgColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(width = if (isSelected) 1.5.dp else 1.dp, color = borderColor, shape = shape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            color = when {
                isSelected -> GreenPrimary
                isToday -> TextPrimary
                hasMeals -> TextPrimary
                else -> TextSecondary
            },
            fontSize = 12.sp,
            fontWeight = if (isSelected || isToday || hasMeals) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1
        )
        if (hasMeals && calories > 0) {
            Text(
                text = formatCompactCalories(calories),
                color = TextSecondary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(goalComparisonColor(calories, calorieGoal))
            )
        } else {
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(text = label, color = TextMuted, fontSize = 10.sp)
    }
}

@Composable
private fun SelectedDayReportCard(
    date: LocalDate,
    today: LocalDate,
    summary: DailySummary?,
    meals: List<MealEntity>,
    calorieGoal: Int,
    onRepeatMeal: (MealEntity) -> Unit,
    onToggleFavorite: (MealEntity) -> Unit,
    onEditMeal: (MealEntity) -> Unit,
    onDeleteMeal: (MealEntity) -> Unit
) {
    val heading = when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.dayOfWeek.name.lowercase(Locale.US).replaceFirstChar { it.titlecase(Locale.US) }
    }
    val totalCalories = summary?.totalCalories ?: meals.sumOf { it.calories }
    val totalProtein = summary?.totalProtein ?: meals.sumOf { it.proteinG }
    val totalCarbs = summary?.totalCarbs ?: meals.sumOf { it.carbsG }
    val totalFats = summary?.totalFats ?: meals.sumOf { it.fatsG }
    val mealCount = if (meals.isNotEmpty()) meals.size else (summary?.mealCount ?: 0)

    CalTrackCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(heading, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                Text(
                    date.format(CalTrackViewModel.fullDateFormatter),
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${formatInt(totalCalories)} kcal",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = if (totalCalories > 0) goalComparisonColor(totalCalories, calorieGoal) else TextPrimary
                )
                Text(
                    "$mealCount ${if (mealCount == 1) "meal" else "meals"}",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        MacroPills(totalProtein, totalCarbs, totalFats)
        Spacer(Modifier.height(12.dp))
        SectionLabel("Meals")
        Spacer(Modifier.height(4.dp))
        if (meals.isEmpty()) {
            Text(
                "No meals logged on ${date.format(CalTrackViewModel.shortDateFormatter)}.",
                color = TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        } else {
            meals.forEach { meal ->
                MealHistoryRow(
                    meal = meal,
                    onRepeatMeal = onRepeatMeal,
                    onToggleFavorite = onToggleFavorite,
                    onEditMeal = onEditMeal,
                    onDeleteMeal = onDeleteMeal
                )
            }
        }
    }
}

@Composable
private fun DayCard(
    day: DayHistory,
    today: LocalDate,
    expanded: Boolean,
    onToggle: () -> Unit,
    onRepeatMeal: (MealEntity) -> Unit,
    onToggleFavorite: (MealEntity) -> Unit,
    onEditMeal: (MealEntity) -> Unit,
    onDeleteMeal: (MealEntity) -> Unit,
    onEditWeight: (WeightEntryEntity) -> Unit,
    onDeleteWeight: (WeightEntryEntity) -> Unit
) {
    val date = parseLocalDateOrNull(day.dateString)
    val title = when {
        date == null -> day.dateString
        date == today -> "Today"
        date == today.minusDays(1) -> "Yesterday"
        else -> date.dayOfWeek.name.lowercase(Locale.US).replaceFirstChar { it.titlecase(Locale.US) }
    }
    CalTrackCard {
        Column(Modifier.clickable(onClick = onToggle)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        date?.format(CalTrackViewModel.shortDateFormatter) ?: day.dateString,
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("${formatInt(day.calories)} kcal", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text("${day.meals.size} meals", color = TextSecondary, fontSize = 12.sp)
                }
                Icon(
                    Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.rotate(if (expanded) 180f else 0f)
                )
            }
            if (day.weightKg != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "${String.format(Locale.US, "%.1f", day.weightKg)} kg" +
                        (day.bmi?.let { "  ·  BMI ${String.format(Locale.US, "%.1f", it)}" } ?: ""),
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(6.dp))
            MacroPills(day.proteinG, day.carbsG, day.fatsG)
        }
        if (expanded) {
            Spacer(Modifier.height(10.dp))
            if (day.weightEntries.isNotEmpty()) {
                SectionLabel("Weight logs")
                Spacer(Modifier.height(4.dp))
                day.weightEntries.forEach { entry ->
                    val time = Instant.ofEpochMilli(entry.timestampMillis)
                        .atZone(ZoneId.systemDefault())
                        .toLocalTime()
                        .format(CalTrackViewModel.timeFormatter)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditWeight(entry) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${String.format(Locale.US, "%.1f", entry.weightKg)} kg",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = TextPrimary
                            )
                            Text(time, color = TextMuted, fontSize = 11.sp)
                        }
                        IconButton(onClick = { onEditWeight(entry) }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = "Edit weight log",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(onClick = { onDeleteWeight(entry) }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete weight log",
                                tint = ObeseRed,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            SectionLabel("Meals")
            Spacer(Modifier.height(4.dp))
            if (day.meals.isEmpty()) {
                Text("No meals logged this day.", color = TextSecondary, fontSize = 13.sp)
            } else {
                day.meals.forEach { meal ->
                    MealHistoryRow(
                        meal = meal,
                        onRepeatMeal = onRepeatMeal,
                        onToggleFavorite = onToggleFavorite,
                        onEditMeal = onEditMeal,
                        onDeleteMeal = onDeleteMeal
                    )
                }
            }
        }
    }
}

@Composable
private fun MealHistoryRow(
    meal: MealEntity,
    onRepeatMeal: (MealEntity) -> Unit,
    onToggleFavorite: (MealEntity) -> Unit,
    onEditMeal: (MealEntity) -> Unit,
    onDeleteMeal: (MealEntity) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEditMeal(meal) }
            .padding(vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!meal.imageUri.isNullOrBlank()) {
                AsyncImage(
                    model = meal.imageUri,
                    contentDescription = meal.title,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(8.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    meal.title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = TextPrimary
                )
                Text(
                    "${meal.mealType} · ${meal.calories} kcal",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(OfflineGreenBg)
                    .clickable { onRepeatMeal(meal) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.Repeat,
                    contentDescription = null,
                    tint = OfflineGreenText,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    "Repeat",
                    color = OfflineGreenText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onToggleFavorite(meal) }, modifier = Modifier.size(30.dp)) {
                    Icon(
                        if (meal.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = if (meal.isFavorite) "Remove from favorites" else "Save as favorite",
                        tint = if (meal.isFavorite) CarbsColor else TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = { onEditMeal(meal) }, modifier = Modifier.size(30.dp)) {
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = "Edit meal",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = { onDeleteMeal(meal) }, modifier = Modifier.size(30.dp)) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete meal",
                        tint = ObeseRed,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WeightChart(state: CalTrackUiState) {
    val points = state.weights
    if (points.size < 2) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFF0FDF4)),
            contentAlignment = Alignment.Center
        ) {
            Text("Log at least two weigh-ins to see the chart.", color = TextSecondary, fontSize = 13.sp)
        }
        return
    }

    val min = points.minOf { it.weightKg }
    val max = points.maxOf { it.weightKg }
    val span = (max - min).let { if (it < 1.0) 1.0 else it }

    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFF0FDF4))
        ) {
            val left = 12f
            val right = size.width - 12f
            val top = 16f
            val bottom = size.height - 16f
            val path = Path()
            val fill = Path()
            points.forEachIndexed { index, entry ->
                val x = left + (right - left) * index / (points.lastIndex.toFloat())
                val y = bottom - ((entry.weightKg - min) / span).toFloat() * (bottom - top)
                if (index == 0) {
                    path.moveTo(x, y)
                    fill.moveTo(x, bottom)
                    fill.lineTo(x, y)
                } else {
                    path.lineTo(x, y)
                    fill.lineTo(x, y)
                }
                if (index == points.lastIndex) {
                    fill.lineTo(x, bottom)
                    fill.close()
                }
            }
            drawPath(fill, color = HistoryLine.copy(alpha = 0.25f))
            drawPath(path, color = HistoryLine, style = Stroke(width = 5f))
            val last = points.last()
            val lastX = right
            val lastY = bottom - ((last.weightKg - min) / span).toFloat() * (bottom - top)
            drawCircle(GreenPrimary, radius = 8f, center = Offset(lastX, lastY))
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val zone = ZoneId.systemDefault()
            val first = Instant.ofEpochMilli(points.first().timestampMillis).atZone(zone).toLocalDate()
            val last = Instant.ofEpochMilli(points.last().timestampMillis).atZone(zone).toLocalDate()
            Text(first.format(CalTrackViewModel.chartDateFormatter), color = TextMuted, fontSize = 11.sp)
            Text("Today", color = TextMuted, fontSize = 11.sp)
            if (abs(first.toEpochDay() - last.toEpochDay()) > 0) {
                // keep trailing label simple
            }
        }
    }
}

private fun parseLocalDateOrNull(value: String): LocalDate? {
    return runCatching { LocalDate.parse(value) }.getOrNull()
}

private fun formatWeekRange(start: LocalDate, end: LocalDate): String {
    return if (start.year == end.year) {
        "${start.format(CalTrackViewModel.shortDateFormatter)} – ${end.format(CalTrackViewModel.shortDateFormatter)}"
    } else {
        "${start.format(CalTrackViewModel.shortDateYearFormatter)} – ${end.format(CalTrackViewModel.shortDateYearFormatter)}"
    }
}

private fun formatCompactCalories(calories: Int): String {
    return when {
        calories <= 0 -> ""
        calories >= 10_000 -> "${calories / 1000}k"
        calories >= 1000 -> {
            val tenths = (calories + 50) / 100
            if (tenths % 10 == 0) {
                "${tenths / 10}k"
            } else {
                String.format(Locale.US, "%.1fk", tenths / 10.0)
            }
        }
        else -> calories.toString()
    }
}

private fun goalComparisonColor(calories: Int, calorieGoal: Int): Color {
    if (calorieGoal <= 0) return GreenPrimary
    val ratio = calories.toDouble() / calorieGoal.toDouble()
    return when {
        ratio < 0.70 -> UnderweightBlue
        ratio <= 1.10 -> GreenPrimary
        ratio <= 1.25 -> CarbsColor
        else -> ObeseRed
    }
}
