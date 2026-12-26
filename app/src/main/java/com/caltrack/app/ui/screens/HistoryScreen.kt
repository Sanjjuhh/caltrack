package com.caltrack.app.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.caltrack.app.domain.DayHistory
import com.caltrack.app.ui.CalTrackUiState
import com.caltrack.app.ui.CalTrackViewModel
import com.caltrack.app.ui.components.AppHeader
import com.caltrack.app.ui.components.CalTrackCard
import com.caltrack.app.ui.components.MacroPills
import com.caltrack.app.ui.components.SectionLabel
import com.caltrack.app.ui.components.formatInt
import com.caltrack.app.ui.theme.GreenPrimary
import com.caltrack.app.ui.theme.HistoryLine
import com.caltrack.app.ui.theme.OfflineGreenText
import com.caltrack.app.ui.theme.TextMuted
import com.caltrack.app.ui.theme.TextPrimary
import com.caltrack.app.ui.theme.TextSecondary
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

@Composable
fun HistoryScreen(
    state: CalTrackUiState,
    onToggleDay: (String) -> Unit,
    onLogWeight: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 0.dp)
    ) {
        item {
            AppHeader(subtitle = "History")
            Spacer(Modifier.height(16.dp))
            CalTrackCard {
                SectionLabel("Weight progress")
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Column {
                        Text(
                            state.latestWeightKg?.let { String.format("%.1f", it) } ?: "--",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("kg current", color = TextSecondary, fontSize = 12.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    state.weekWeightChangeKg?.let { change ->
                        val label = if (change > 0) "+${String.format("%.1f", change)}" else String.format("%.1f", change)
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
                    modifier = Modifier.fillMaxWidth().height(48.dp),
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
            item { Text("No history yet. Log a meal or weight to get started.", color = TextSecondary) }
        } else {
            items(state.history, key = { it.dateString }) { day ->
                DayCard(
                    day = day,
                    today = state.todayDate,
                    expanded = day.dateString in state.expandedDates,
                    onToggle = { onToggleDay(day.dateString) }
                )
                Spacer(Modifier.height(10.dp))
            }
        }

        item {
            Row(
                modifier = Modifier.padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = OfflineGreenText, modifier = Modifier.size(14.dp))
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
private fun DayCard(
    day: DayHistory,
    today: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val date = LocalDate.parse(day.dateString)
    val title = when {
        day.dateString == today -> "Today"
        date == LocalDate.parse(today).minusDays(1) -> "Yesterday"
        else -> date.dayOfWeek.name.lowercase().replaceFirstChar { it.titlecase() }
    }
    CalTrackCard {
        Column(Modifier.clickable(onClick = onToggle)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(date.format(CalTrackViewModel.shortDateFormatter), color = TextMuted, fontSize = 12.sp)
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
                    "${String.format("%.1f", day.weightKg)} kg" +
                        (day.bmi?.let { "  ·  BMI ${String.format("%.1f", it)}" } ?: ""),
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(6.dp))
            MacroPills(day.proteinG, day.carbsG, day.fatsG)
        }
        if (expanded) {
            Spacer(Modifier.height(10.dp))
            if (day.meals.isEmpty()) {
                Text("No meals logged this day.", color = TextSecondary, fontSize = 13.sp)
            } else {
                day.meals.forEach { meal ->
                    Row(
                        modifier = Modifier.padding(vertical = 6.dp),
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
                            Text(meal.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("${meal.mealType} · ${meal.calories} kcal", color = TextMuted, fontSize = 11.sp)
                        }
                    }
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
