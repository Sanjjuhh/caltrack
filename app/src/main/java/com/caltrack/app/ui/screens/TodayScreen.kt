package com.caltrack.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.caltrack.app.data.local.entity.MealEntity
import com.caltrack.app.data.remote.GeminiFoodAnalyzer
import com.caltrack.app.domain.BmiCategory
import com.caltrack.app.ui.CalTrackUiState
import com.caltrack.app.ui.CalTrackViewModel
import com.caltrack.app.ui.components.AppHeader
import com.caltrack.app.ui.components.CalTrackCard
import com.caltrack.app.ui.components.MacroPills
import com.caltrack.app.ui.components.SectionLabel
import com.caltrack.app.ui.components.formatInt
import com.caltrack.app.ui.theme.CarbsColor
import com.caltrack.app.ui.theme.ChipBackground
import com.caltrack.app.ui.theme.ErrorBg
import com.caltrack.app.ui.theme.ErrorText
import com.caltrack.app.ui.theme.FatsColor
import com.caltrack.app.ui.theme.GreenPrimary
import com.caltrack.app.ui.theme.NormalGreen
import com.caltrack.app.ui.theme.ObeseRed
import com.caltrack.app.ui.theme.OfflineGreenBg
import com.caltrack.app.ui.theme.OfflineGreenText
import com.caltrack.app.ui.theme.OverweightYellow
import com.caltrack.app.ui.theme.ProteinColor
import com.caltrack.app.ui.theme.SnapGradientEnd
import com.caltrack.app.ui.theme.SnapGradientStart
import com.caltrack.app.ui.theme.TextMuted
import com.caltrack.app.ui.theme.TextPrimary
import com.caltrack.app.ui.theme.TextSecondary
import com.caltrack.app.ui.theme.UnderweightBlue
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun TodayScreen(
    state: CalTrackUiState,
    onTakePhoto: () -> Unit,
    onUpload: () -> Unit,
    onQuickAdd: () -> Unit,
    onLogWeight: () -> Unit,
    onEditGoals: () -> Unit,
    onRepeatMeal: (MealEntity) -> Unit,
    onToggleFavorite: (MealEntity) -> Unit,
    onEditMeal: (MealEntity) -> Unit,
    onDeleteMeal: (MealEntity) -> Unit
) {
    val todayLabel = LocalDate.parse(state.todayDate)
        .format(CalTrackViewModel.displayDateFormatter)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp)
    ) {
        AppHeader(subtitle = "Today")
        Spacer(Modifier.height(18.dp))
        Text(todayLabel, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextPrimary)
        Spacer(Modifier.height(14.dp))

        CalTrackCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionLabel("Energy balance")
                Text(
                    "Goal ${formatInt(state.calorieGoal)} kcal · Edit",
                    color = GreenPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(onClick = onEditGoals)
                )
            }
            Spacer(Modifier.height(10.dp))
            val remainingCalories = state.calorieGoal - state.todayCalories
            val isOverCalories = remainingCalories < 0
            val calorieProgress = if (state.calorieGoal > 0) {
                (state.todayCalories.toFloat() / state.calorieGoal.toFloat()).coerceIn(0f, 1f)
            } else 0f
            val caloriePct = if (state.calorieGoal > 0) {
                ((state.todayCalories * 100f) / state.calorieGoal).toInt()
            } else 0

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        formatInt(state.todayCalories),
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text("kcal consumed", color = TextSecondary, fontSize = 13.sp)
                }
                Box(
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isOverCalories) ErrorBg else OfflineGreenBg)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        if (isOverCalories) {
                            "${formatInt(-remainingCalories)} kcal over"
                        } else {
                            "${formatInt(remainingCalories)} kcal left"
                        },
                        color = if (isOverCalories) ErrorText else OfflineGreenText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ChipBackground)
            ) {
                if (calorieProgress > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(calorieProgress)
                            .height(10.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isOverCalories) ObeseRed else GreenPrimary)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "$caloriePct% of daily goal",
                color = TextMuted,
                fontSize = 11.sp
            )

            Spacer(Modifier.height(16.dp))
            SectionLabel("Macro distribution")
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MacroProgressRow("Protein", state.todayProtein, state.proteinGoalG, ProteinColor)
                MacroProgressRow("Carbs", state.todayCarbs, state.carbsGoalG, CarbsColor)
                MacroProgressRow("Fats", state.todayFats, state.fatsGoalG, FatsColor)
            }
        }

        Spacer(Modifier.height(12.dp))
        CalTrackCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Body Composition", fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Text(
                    "Update",
                    color = GreenPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(onClick = onLogWeight)
                )
            }
            if (state.heightCm != null) {
                Text(
                    "Height: ${state.heightCm} cm",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    state.latestWeightKg?.let { String.format("%.1f", it) } ?: "--",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(Modifier.width(6.dp))
                Text("kg", color = TextSecondary, modifier = Modifier.padding(bottom = 6.dp))
                Spacer(Modifier.weight(1f))
                state.bmi?.let { bmi ->
                    val category = state.bmiCategory
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            String.format("BMI %.1f", bmi),
                            fontWeight = FontWeight.SemiBold,
                            color = bmiColor(category)
                        )
                        Text(category?.label ?: "", color = TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(SnapGradientStart, SnapGradientEnd)))
                .padding(16.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Snap & Log with AI", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(GeminiFoodAnalyzer.modelShortDisplayName, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    "Instant nutrient estimation from photo",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionChip("Take Photo", Icons.Outlined.CameraAlt, onTakePhoto, Modifier.weight(1f))
                    ActionChip("Upload File", Icons.Outlined.PhotoLibrary, onUpload, Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                        .clickable(onClick = onQuickAdd)
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Log Calories Manually",
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        fontSize = 13.sp
                    )
                }
            }
        }

        if (state.favoriteMeals.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Favorites", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                Text("Tap to repeat", color = TextMuted, fontSize = 12.sp)
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.favoriteMeals, key = { it.id }) { fav ->
                    FavoriteMealChip(meal = fav, onClick = { onRepeatMeal(fav) })
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("Logged Meals", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        if (state.todayMeals.isEmpty()) {
            Text("No meals logged yet today.", color = TextSecondary, fontSize = 14.sp)
        } else {
            state.todayMeals.forEach { meal ->
                MealRow(
                    meal = meal,
                    onToggleFavorite = { onToggleFavorite(meal) },
                    onEdit = { onEditMeal(meal) },
                    onDelete = { onDeleteMeal(meal) }
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun MacroProgressRow(label: String, consumed: Int, goal: Int, color: Color) {
    val remaining = goal - consumed
    val isOver = remaining < 0
    val progress = if (goal > 0) (consumed.toFloat() / goal.toFloat()).coerceIn(0f, 1f) else 0f

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(Modifier.width(8.dp))
                Text(label, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${consumed}g / ${goal}g",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isOver) "${-remaining}g over" else "${remaining}g left",
                    color = if (isOver) ObeseRed else color,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(color.copy(alpha = 0.14f))
        ) {
            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(8.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isOver) ObeseRed else color)
                )
            }
        }
    }
}

@Composable
private fun ActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = SnapGradientStart, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 13.sp)
    }
}

@Composable
private fun FavoriteMealChip(
    meal: MealEntity,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .widthIn(min = 144.dp, max = 200.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = CarbsColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        meal.mealType.uppercase(),
                        color = TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(OfflineGreenBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = "Repeat meal",
                        tint = OfflineGreenText,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                meal.title,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "${meal.calories} kcal · P${meal.proteinG} C${meal.carbsG} F${meal.fatsG}",
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MealRow(
    meal: MealEntity,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    CalTrackCard(modifier = Modifier.clickable(onClick = onEdit)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!meal.imageUri.isNullOrBlank()) {
                AsyncImage(
                    model = meal.imageUri,
                    contentDescription = meal.title,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ChipBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Restaurant, contentDescription = null, tint = TextSecondary)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                val time = Instant.ofEpochMilli(meal.timestampMillis)
                    .atZone(ZoneId.systemDefault())
                    .toLocalTime()
                    .format(CalTrackViewModel.timeFormatter)
                Text(
                    "${meal.mealType.uppercase()}  ·  $time",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    meal.title,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MacroPills(meal.proteinG, meal.carbsG, meal.fatsG)
            }
            Spacer(Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.size(26.dp)) {
                        Icon(
                            if (meal.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = if (meal.isFavorite) "Remove from favorites" else "Save as favorite",
                            tint = if (meal.isFavorite) CarbsColor else TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(2.dp))
                    Text(
                        "${meal.calories}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = TextPrimary
                    )
                }
                Text("kcal", color = TextMuted, fontSize = 10.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = "Edit meal",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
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
}

private fun bmiColor(category: BmiCategory?): Color = when (category) {
    BmiCategory.Underweight -> UnderweightBlue
    BmiCategory.Normal -> NormalGreen
    BmiCategory.Overweight -> OverweightYellow
    BmiCategory.Obese -> ObeseRed
    null -> TextSecondary
}
