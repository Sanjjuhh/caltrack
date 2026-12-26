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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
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
import com.caltrack.app.ui.theme.FatsColor
import com.caltrack.app.ui.theme.GreenPrimary
import com.caltrack.app.ui.theme.NormalGreen
import com.caltrack.app.ui.theme.ObeseRed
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
    onLogWeight: () -> Unit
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
            SectionLabel("Energy balance")
            Spacer(Modifier.height(8.dp))
            Text(
                formatInt(state.todayCalories),
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text("kcal consumed", color = TextSecondary, fontSize = 14.sp)
            Spacer(Modifier.height(16.dp))
            SectionLabel("Macro distribution")
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MacroStat("Protein", state.todayProtein, ProteinColor)
                MacroStat("Carbs", state.todayCarbs, CarbsColor)
                MacroStat("Fats", state.todayFats, FatsColor)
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
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("Logged Meals", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        if (state.todayMeals.isEmpty()) {
            Text("No meals logged yet today.", color = TextSecondary, fontSize = 14.sp)
        } else {
            state.todayMeals.forEach { meal ->
                MealRow(meal)
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun MacroStat(label: String, grams: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(90.dp)) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.height(6.dp))
        Text(label, color = TextSecondary, fontSize = 12.sp)
        Text("${grams}g", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = TextPrimary)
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
private fun MealRow(meal: MealEntity) {
    CalTrackCard {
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
                Text(meal.title, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 1)
                MacroPills(meal.proteinG, meal.carbsG, meal.fatsG)
            }
            Text(
                "${meal.calories}",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = TextPrimary
            )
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
