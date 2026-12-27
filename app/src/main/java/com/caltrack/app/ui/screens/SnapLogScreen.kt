package com.caltrack.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.caltrack.app.data.remote.GeminiFoodAnalyzer
import com.caltrack.app.domain.MealType
import com.caltrack.app.ui.CalTrackViewModel
import com.caltrack.app.ui.SnapDraft
import com.caltrack.app.ui.components.AppHeader
import com.caltrack.app.ui.components.CalTrackCard
import com.caltrack.app.ui.components.NumberStepper
import com.caltrack.app.ui.components.SectionLabel
import com.caltrack.app.ui.theme.CarbsColor
import com.caltrack.app.ui.theme.ChipBackground
import com.caltrack.app.ui.theme.ErrorBg
import com.caltrack.app.ui.theme.ErrorText
import com.caltrack.app.ui.theme.FatsColor
import com.caltrack.app.ui.theme.GreenPrimary
import com.caltrack.app.ui.theme.ObeseRed
import com.caltrack.app.ui.theme.OfflineGreenBg
import com.caltrack.app.ui.theme.OfflineGreenText
import com.caltrack.app.ui.theme.ProteinColor
import com.caltrack.app.ui.theme.TextMuted
import com.caltrack.app.ui.theme.TextPrimary
import com.caltrack.app.ui.theme.TextSecondary
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SnapLogScreen(
    snap: SnapDraft,
    onTakePhoto: () -> Unit,
    onGallery: () -> Unit,
    onManualEntry: () -> Unit,
    onTitleChange: (String) -> Unit,
    onMealType: (MealType) -> Unit,
    onTimeChange: (Long) -> Unit,
    onCalories: (Int) -> Unit,
    onProtein: (Int) -> Unit,
    onCarbs: (Int) -> Unit,
    onFats: (Int) -> Unit,
    onRetry: () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    val zone = ZoneId.systemDefault()
    val dateTime = Instant.ofEpochMilli(snap.timestampMillis).atZone(zone).toLocalDateTime()
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp)
    ) {
        AppHeader(subtitle = "Snap And Log")
        Spacer(Modifier.height(16.dp))

        if (snap.imageUri == null) {
            snap.error?.let { error ->
                ErrorBanner(
                    message = error,
                    showManualHint = false
                )
                Spacer(Modifier.height(12.dp))
            }
            CalTrackCard {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Restaurant, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Capture a meal to estimate macros", color = TextSecondary)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onTakePhoto, colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)) {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Take Photo")
                        }
                        OutlinedButton(onClick = onGallery) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Gallery")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = onManualEntry) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = null,
                            tint = GreenPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Enter Calories Manually",
                            color = GreenPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            return@Column
        }

        snap.confidence?.let { confidence ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ChipBackground)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(GeminiFoodAnalyzer.modelDisplayName, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                }
                Text(
                    "${String.format("%.1f", confidence * 100)}% Confidence",
                    color = GreenPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                snap.title.ifBlank { "Analyzing meal" },
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = TextPrimary
            )
            Text("AI Vision analysis estimated macros. Please review and calibrate below.", color = TextSecondary, fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
        }

        Box {
            AsyncImage(
                model = snap.imageUri,
                contentDescription = snap.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(22.dp)),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .padding(12.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    when {
                        snap.analyzing -> "Analyzing…"
                        snap.error != null -> "Analysis Failed"
                        else -> "Captured & Analysed"
                    },
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onTakePhoto, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Retake")
            }
            OutlinedButton(onClick = onGallery, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Gallery")
            }
        }

        if (snap.analyzing) {
            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(color = GreenPrimary)
            }
        }

        snap.error?.let { error ->
            Spacer(Modifier.height(12.dp))
            ErrorBanner(
                message = error,
                showManualHint = true,
                onRetry = if (snap.canRetry && !snap.analyzing) onRetry else null
            )
        }

        Spacer(Modifier.height(16.dp))
        SectionLabel("Meal Description")
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = snap.title,
            onValueChange = onTitleChange,
            placeholder = { Text("e.g., Grilled chicken salad", color = TextMuted) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = GreenPrimary,
                unfocusedBorderColor = Color(0xFFCBD5E1),
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = GreenPrimary,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                SectionLabel("Meal Slot")
                Spacer(Modifier.height(6.dp))
                MealTypeSelector(snap.mealType, onMealType)
            }
            Column(Modifier.weight(1f)) {
                SectionLabel("Log Time")
                Spacer(Modifier.height(6.dp))
                val today = LocalDate.now(zone)
                val dateLabel = if (dateTime.toLocalDate() == today) "Today" else dateTime.toLocalDate().format(CalTrackViewModel.shortDateFormatter)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ChipBackground)
                        .clickable { showDate = true }
                        .padding(14.dp)
                ) {
                    Text("$dateLabel, ${dateTime.toLocalTime().format(CalTrackViewModel.timeFormatter)}")
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        CalTrackCard {
            SectionLabel("Total Energy")
            Spacer(Modifier.height(6.dp))
            NumberStepper(value = snap.calories, onChange = onCalories, step = 10)
            Text(
                "kcal",
                color = TextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            MacroBalanceBar(snap.proteinG, snap.carbsG, snap.fatsG)
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MacroStepperCard("Protein", snap.proteinG, ProteinColor, onProtein, Modifier.weight(1f))
            MacroStepperCard("Carbs", snap.carbsG, CarbsColor, onCarbs, Modifier.weight(1f))
            MacroStepperCard("Fats", snap.fatsG, FatsColor, onFats, Modifier.weight(1f))
        }

        snap.saveError?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = ObeseRed, fontSize = 13.sp)
        }

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(OfflineGreenBg)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = OfflineGreenText, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Column {
                Text("Offline & Encrypted Storage", fontWeight = FontWeight.SemiBold, color = OfflineGreenText, fontSize = 13.sp)
                Text("Saved only on this device in the local SQLite database.", color = TextSecondary, fontSize = 11.sp)
            }
        }

        Spacer(Modifier.height(14.dp))
        Button(
            onClick = onSave,
            enabled = !snap.analyzing,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Save to Local Log", fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
            Text("Cancel", color = TextSecondary)
        }
    }

    if (showDate) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = snap.timestampMillis)
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    val selected = picker.selectedDateMillis ?: snap.timestampMillis
                    val selectedDate = Instant.ofEpochMilli(selected).atZone(zone).toLocalDate()
                    val merged = LocalDateTime.of(selectedDate, dateTime.toLocalTime())
                        .atZone(zone).toInstant().toEpochMilli()
                    onTimeChange(merged)
                    showDate = false
                    showTime = true
                }) { Text("Next") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = picker)
        }
    }

    if (showTime) {
        val timeState = rememberTimePickerState(
            initialHour = dateTime.hour,
            initialMinute = dateTime.minute,
            is24Hour = false
        )
        DatePickerDialog(
            onDismissRequest = { showTime = false },
            confirmButton = {
                TextButton(onClick = {
                    val merged = dateTime.withHour(timeState.hour).withMinute(timeState.minute)
                        .atZone(zone).toInstant().toEpochMilli()
                    onTimeChange(merged)
                    showTime = false
                }) { Text("Done") }
            },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text("Cancel") } }
        ) {
            Box(Modifier.padding(16.dp)) { TimePicker(state = timeState) }
        }
    }
}

@Composable
private fun ErrorBanner(
    message: String,
    showManualHint: Boolean,
    onRetry: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ErrorBg)
            .border(1.dp, ObeseRed.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                Icons.Outlined.ErrorOutline,
                contentDescription = "Error",
                tint = ObeseRed,
                modifier = Modifier.size(20.dp).padding(top = 1.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Couldn't analyze photo",
                    fontWeight = FontWeight.SemiBold,
                    color = ErrorText,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    message,
                    color = ErrorText,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                if (showManualHint) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "You can retry or enter the meal details manually below.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }
        if (onRetry != null) {
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(onClick = onRetry) {
                    Text("Retry", color = ErrorText, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun MealTypeSelector(selected: MealType, onSelect: (MealType) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        MealType.entries.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { type ->
                    val active = type == selected
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) GreenPrimary else ChipBackground)
                            .clickable { onSelect(type) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            type.label,
                            color = if (active) Color.White else TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroBalanceBar(protein: Int, carbs: Int, fats: Int) {
    val total = (protein + carbs + fats).coerceAtLeast(1)
    val p = protein / total.toFloat()
    val c = carbs / total.toFloat()
    val f = fats / total.toFloat()
    SectionLabel("Macro Balance")
    Spacer(Modifier.height(6.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(20.dp))
    ) {
        Box(Modifier.weight(p.coerceAtLeast(0.001f)).fillMaxSize().background(ProteinColor))
        Box(Modifier.weight(c.coerceAtLeast(0.001f)).fillMaxSize().background(CarbsColor))
        Box(Modifier.weight(f.coerceAtLeast(0.001f)).fillMaxSize().background(FatsColor))
    }
    Spacer(Modifier.height(6.dp))
    Text(
        "${(p * 100).toInt()}% P  ·  ${(c * 100).toInt()}% C  ·  ${(f * 100).toInt()}% F",
        color = TextMuted,
        fontSize = 12.sp
    )
}

@Composable
private fun MacroStepperCard(
    label: String,
    value: Int,
    color: Color,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = color, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        NumberStepper(
            value = value,
            onChange = onChange,
            step = 1,
            valueColor = color,
            textSize = 18.sp,
            buttonSize = 26.dp
        )
        Spacer(Modifier.height(2.dp))
        Text("g", color = TextMuted, fontSize = 11.sp)
    }
}
