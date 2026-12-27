package com.caltrack.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.caltrack.app.domain.BiologicalSex
import com.caltrack.app.domain.BmiCalculator
import com.caltrack.app.domain.BmiCategory
import com.caltrack.app.ui.CalTrackUiState
import com.caltrack.app.ui.components.AppHeader
import com.caltrack.app.ui.components.CalTrackCard
import com.caltrack.app.ui.components.SectionLabel
import com.caltrack.app.ui.components.formatInt
import com.caltrack.app.ui.theme.ChipBackground
import com.caltrack.app.ui.theme.GreenPrimary
import com.caltrack.app.ui.theme.NormalGreen
import com.caltrack.app.ui.theme.ObeseRed
import com.caltrack.app.ui.theme.OverweightYellow
import com.caltrack.app.ui.theme.TextMuted
import com.caltrack.app.ui.theme.TextPrimary
import com.caltrack.app.ui.theme.TextSecondary
import com.caltrack.app.ui.theme.UnderweightBlue

@Composable
fun ProfileScreen(
    state: CalTrackUiState,
    onHeight: (String) -> Unit,
    onWeight: (String) -> Unit,
    onAge: (String) -> Unit,
    onSex: (BiologicalSex) -> Unit,
    onCalorieGoal: (String) -> Unit,
    onProteinGoal: (String) -> Unit,
    onCarbsGoal: (String) -> Unit,
    onFatsGoal: (String) -> Unit,
    onSave: () -> Unit
) {
    val form = state.profileForm
    val height = form.heightCm.toIntOrNull()
    val weight = form.weightKg.replace(',', '.').toDoubleOrNull()
    val liveBmi = if (height != null && weight != null) BmiCalculator.calculate(weight, height) else state.bmi
    val liveCategory = liveBmi?.let { BmiCategory.from(it) } ?: state.bmiCategory

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp)
    ) {
        AppHeader(subtitle = "Profile")
        Spacer(Modifier.height(16.dp))
        Text("Profile & Health Metrics", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text(
            "Used to compute your BMI. Stored 100% locally.",
            color = TextSecondary,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(14.dp))

        CalTrackCard {
            SectionLabel("Current indicator")
            Spacer(Modifier.height(6.dp))
            liveCategory?.let {
                Text(
                    "${it.label} (${it.rangeLabel})",
                    color = categoryColor(it),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }
            Text(
                liveBmi?.let { String.format("%.1f", it) } ?: "--",
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text("BMI", color = TextMuted, fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
            BmiSpectrum(liveBmi)
            Spacer(Modifier.height(8.dp))
            Text("BMI = weight (kg) / [height (m)]²", color = TextMuted, fontSize = 11.sp)
            if (height != null && weight != null) {
                Text(
                    "Calculated from: Height ${height} cm  ·  Latest Weight ${String.format("%.1f", weight)} kg",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("Physical Attributes", fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GreenPrimary,
            unfocusedBorderColor = Color(0xFFCBD5E1),
            focusedLabelColor = GreenPrimary,
            unfocusedLabelColor = TextSecondary,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedSuffixColor = TextSecondary,
            unfocusedSuffixColor = TextSecondary,
            focusedSupportingTextColor = TextMuted,
            unfocusedSupportingTextColor = TextMuted,
            cursorColor = GreenPrimary,
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White
        )
        OutlinedTextField(
            value = form.heightCm,
            onValueChange = onHeight,
            label = { Text("Height") },
            suffix = { Text("cm") },
            supportingText = { Text("Required for BMI") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = fieldColors,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = form.weightKg,
            onValueChange = onWeight,
            label = { Text("Latest Weight") },
            suffix = { Text("kg") },
            supportingText = { Text("Auto-syncs from meal scale logs") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = fieldColors,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = form.age,
            onValueChange = onAge,
            label = { Text("Age") },
            suffix = { Text("years") },
            supportingText = { Text("Optional") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = fieldColors,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(10.dp))
        SectionLabel("Biological Sex")
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            BiologicalSex.entries.forEach { sex ->
                val selected = form.sex == sex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) GreenPrimary else ChipBackground)
                        .clickable { onSex(sex) }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        sex.label,
                        color = if (selected) Color.White else TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("Daily Targets", fontWeight = FontWeight.SemiBold)
        Text(
            "Shown as progress bars and remaining totals on Today.",
            color = TextSecondary,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = form.calorieGoal,
            onValueChange = onCalorieGoal,
            label = { Text("Daily Calorie Goal") },
            suffix = { Text("kcal") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = fieldColors,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = form.proteinGoalG,
                onValueChange = onProteinGoal,
                label = { Text("Protein") },
                suffix = { Text("g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = form.carbsGoalG,
                onValueChange = onCarbsGoal,
                label = { Text("Carbs") },
                suffix = { Text("g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = form.fatsGoalG,
                onValueChange = onFatsGoal,
                label = { Text("Fat") },
                suffix = { Text("g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }
        val pGoal = form.proteinGoalG.toIntOrNull()
        val cGoal = form.carbsGoalG.toIntOrNull()
        val fGoal = form.fatsGoalG.toIntOrNull()
        if (pGoal != null && cGoal != null && fGoal != null) {
            val macroKcal = pGoal * 4 + cGoal * 4 + fGoal * 9
            Spacer(Modifier.height(6.dp))
            Text(
                "Macro total: ~${formatInt(macroKcal)} kcal (4P + 4C + 9F)",
                color = TextMuted,
                fontSize = 11.sp
            )
        }

        form.error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = ObeseRed, fontSize = 13.sp)
        }
        if (form.saved) {
            Spacer(Modifier.height(8.dp))
            Text("Profile saved locally.", color = GreenPrimary, fontSize = 13.sp)
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Save Profile to SQLite", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BmiSpectrum(bmi: Double?) {
    val minBmi = 15.0
    val maxBmi = 40.0
    val span = maxBmi - minBmi

    Column(Modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            val dotSize = 18.dp
            val maxOffset = (maxWidth - dotSize).coerceAtLeast(0.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            0.0f to UnderweightBlue,
                            0.14f to UnderweightBlue,
                            0.14f to NormalGreen,
                            0.40f to NormalGreen,
                            0.40f to OverweightYellow,
                            0.60f to OverweightYellow,
                            0.60f to ObeseRed,
                            1.0f to ObeseRed
                        )
                    )
            )
            val fraction = (((bmi ?: 18.5) - minBmi) / span).toFloat().coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .offset(x = maxOffset * fraction)
                    .size(dotSize)
                    .border(2.dp, Color.White, CircleShape)
                    .clip(CircleShape)
                    .background(categoryColor(bmi?.let { BmiCategory.from(it) }))
            )
        }
        Spacer(Modifier.height(4.dp))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val trackWidth = maxWidth
            Text(
                "18.5",
                fontSize = 10.sp,
                color = TextMuted,
                modifier = Modifier.offset(x = (trackWidth * 0.14f - 10.dp).coerceAtLeast(0.dp))
            )
            Text(
                "25.0",
                fontSize = 10.sp,
                color = TextMuted,
                modifier = Modifier.offset(x = (trackWidth * 0.40f - 10.dp).coerceAtLeast(0.dp))
            )
            Text(
                "30.0",
                fontSize = 10.sp,
                color = TextMuted,
                modifier = Modifier.offset(x = (trackWidth * 0.60f - 10.dp).coerceAtLeast(0.dp))
            )
        }
    }
}

private fun categoryColor(category: BmiCategory?): Color = when (category) {
    BmiCategory.Underweight -> UnderweightBlue
    BmiCategory.Normal -> NormalGreen
    BmiCategory.Overweight -> OverweightYellow
    BmiCategory.Obese -> ObeseRed
    null -> TextSecondary
}
