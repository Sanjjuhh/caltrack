package com.caltrack.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.caltrack.app.domain.MealType
import com.caltrack.app.ui.AddMealDraft
import com.caltrack.app.ui.CalTrackViewModel
import com.caltrack.app.ui.DeleteTarget
import com.caltrack.app.ui.EditMealDraft
import com.caltrack.app.ui.EditWeightDraft
import com.caltrack.app.ui.theme.ChipBackground
import com.caltrack.app.ui.theme.GreenPrimary
import com.caltrack.app.ui.theme.ObeseRed
import com.caltrack.app.ui.theme.SnapGradientStart
import com.caltrack.app.ui.theme.TextMuted
import com.caltrack.app.ui.theme.TextPrimary
import com.caltrack.app.ui.theme.TextSecondary
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
private fun dialogFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GreenPrimary,
    unfocusedBorderColor = Color(0xFFCBD5E1),
    focusedLabelColor = GreenPrimary,
    unfocusedLabelColor = TextSecondary,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedSuffixColor = TextSecondary,
    unfocusedSuffixColor = TextSecondary,
    cursorColor = GreenPrimary
)

@Composable
private fun MealFormFields(
    title: String,
    titlePlaceholder: String,
    mealType: MealType,
    calories: String,
    proteinG: String,
    carbsG: String,
    fatsG: String,
    macrosOptional: Boolean,
    error: String?,
    descriptionFirst: Boolean = false,
    estimateAction: (@Composable () -> Unit)? = null,
    onTitleChange: (String) -> Unit,
    onMealTypeChange: (MealType) -> Unit,
    onCaloriesChange: (String) -> Unit,
    onProteinChange: (String) -> Unit,
    onCarbsChange: (String) -> Unit,
    onFatsChange: (String) -> Unit
) {
    val colors = dialogFieldColors()

    val descriptionBlock: @Composable () -> Unit = {
        OutlinedTextField(
            value = title,
            onValueChange = onTitleChange,
            label = {
                Text(
                    if (descriptionFirst) "Meal name / description"
                    else if (macrosOptional) "Description (optional)"
                    else "Meal description"
                )
            },
            placeholder = { Text(titlePlaceholder, color = TextMuted) },
            colors = colors,
            shape = RoundedCornerShape(14.dp),
            singleLine = !descriptionFirst,
            maxLines = if (descriptionFirst) 3 else 1,
            modifier = Modifier.fillMaxWidth()
        )
        estimateAction?.invoke()
    }

    val caloriesField: @Composable () -> Unit = {
        OutlinedTextField(
            value = calories,
            onValueChange = onCaloriesChange,
            label = { Text("Calories") },
            suffix = { Text("kcal") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = colors,
            shape = RoundedCornerShape(14.dp),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (descriptionFirst) {
        descriptionBlock()
        caloriesField()
    } else {
        caloriesField()
        descriptionBlock()
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Meal slot", fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MealType.entries.forEach { type ->
                val selected = type == mealType
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) GreenPrimary else ChipBackground)
                        .clickable { onMealTypeChange(type) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (type == MealType.Breakfast) "Brkfst" else type.label,
                        color = if (selected) Color.White else TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (macrosOptional) {
            Text(
                "Macros (optional)",
                fontSize = 12.sp,
                color = TextSecondary,
                fontWeight = FontWeight.Medium
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = proteinG,
                onValueChange = onProteinChange,
                label = { Text("P") },
                suffix = { Text("g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = colors,
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = carbsG,
                onValueChange = onCarbsChange,
                label = { Text("C") },
                suffix = { Text("g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = colors,
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = fatsG,
                onValueChange = onFatsChange,
                label = { Text("F") },
                suffix = { Text("g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = colors,
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
    error?.let {
        Text(it, color = ObeseRed, fontSize = 13.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMealDialog(
    draft: AddMealDraft,
    onTitleChange: (String) -> Unit,
    onEstimate: () -> Unit,
    onMealTypeChange: (MealType) -> Unit,
    onDateSelected: (Long) -> Unit,
    onCaloriesChange: (String) -> Unit,
    onProteinChange: (String) -> Unit,
    onCarbsChange: (String) -> Unit,
    onFatsChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val zone = ZoneId.systemDefault()
    val entryDate = Instant.ofEpochMilli(draft.timestampMillis).atZone(zone).toLocalDate()
    val today = LocalDate.now(zone)
    val dateLabel = if (entryDate == today) {
        "Today"
    } else {
        entryDate.format(CalTrackViewModel.shortDateFormatter)
    }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Log calories", fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(
                        "Add manually without a photo",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Normal
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ChipBackground)
                        .clickable { showDatePicker = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.CalendarToday,
                        contentDescription = "Change date",
                        tint = TextSecondary,
                        modifier = Modifier.width(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        dateLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MealFormFields(
                    title = draft.title,
                    titlePlaceholder = "e.g., 2 rotis, 1 bowl dal tadka",
                    mealType = draft.mealType,
                    calories = draft.calories,
                    proteinG = draft.proteinG,
                    carbsG = draft.carbsG,
                    fatsG = draft.fatsG,
                    macrosOptional = true,
                    error = draft.error,
                    descriptionFirst = true,
                    estimateAction = {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Button(
                                onClick = onEstimate,
                                enabled = draft.title.isNotBlank() && !draft.estimating,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SnapGradientStart,
                                    contentColor = Color.White,
                                    disabledContainerColor = ChipBackground,
                                    disabledContentColor = TextMuted
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                            ) {
                                if (draft.estimating) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = SnapGradientStart
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "Estimating…",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                } else {
                                    Icon(
                                        Icons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Estimate with AI",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            draft.estimateError?.let { msg ->
                                Text(
                                    text = msg,
                                    color = ObeseRed,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    },
                    onTitleChange = onTitleChange,
                    onMealTypeChange = onMealTypeChange,
                    onCaloriesChange = onCaloriesChange,
                    onProteinChange = onProteinChange,
                    onCarbsChange = onCarbsChange,
                    onFatsChange = onFatsChange
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Add Meal", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )

    if (showDatePicker) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = draft.timestampMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        picker.selectedDateMillis?.let(onDateSelected)
                        showDatePicker = false
                    }
                ) {
                    Text("Done", color = GreenPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        ) {
            DatePicker(state = picker)
        }
    }
}

@Composable
fun EditMealDialog(
    draft: EditMealDraft,
    onTitleChange: (String) -> Unit,
    onMealTypeChange: (MealType) -> Unit,
    onCaloriesChange: (String) -> Unit,
    onProteinChange: (String) -> Unit,
    onCarbsChange: (String) -> Unit,
    onFatsChange: (String) -> Unit,
    onDelete: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val zoned = Instant.ofEpochMilli(draft.meal.timestampMillis).atZone(ZoneId.systemDefault())
    val subtitle = "${zoned.toLocalDate().format(CalTrackViewModel.shortDateFormatter)} · ${zoned.toLocalTime().format(CalTrackViewModel.timeFormatter)}"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Column {
                Text("Edit meal", fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(subtitle, fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.Normal)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MealFormFields(
                    title = draft.title,
                    titlePlaceholder = "Meal name",
                    mealType = draft.mealType,
                    calories = draft.calories,
                    proteinG = draft.proteinG,
                    carbsG = draft.carbsG,
                    fatsG = draft.fatsG,
                    macrosOptional = false,
                    error = draft.error,
                    onTitleChange = onTitleChange,
                    onMealTypeChange = onMealTypeChange,
                    onCaloriesChange = onCaloriesChange,
                    onProteinChange = onProteinChange,
                    onCarbsChange = onCarbsChange,
                    onFatsChange = onFatsChange
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    TextButton(onClick = onDelete) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = ObeseRed
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Delete meal", color = ObeseRed, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Save", color = GreenPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
fun EditWeightDialog(
    draft: EditWeightDraft,
    onValueChange: (String) -> Unit,
    onDelete: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val zoned = Instant.ofEpochMilli(draft.entry.timestampMillis).atZone(ZoneId.systemDefault())
    val subtitle = "${zoned.toLocalDate().format(CalTrackViewModel.shortDateFormatter)} · ${zoned.toLocalTime().format(CalTrackViewModel.timeFormatter)}"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Column {
                Text("Edit weight log", fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(subtitle, fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.Normal)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft.weightText,
                    onValueChange = onValueChange,
                    label = { Text("Weight") },
                    suffix = { Text("kg") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                draft.error?.let {
                    Text(it, color = ObeseRed, fontSize = 13.sp)
                }
                TextButton(onClick = onDelete) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = ObeseRed
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Delete entry", color = ObeseRed, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Save", color = GreenPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
fun ConfirmDeleteDialog(
    target: DeleteTarget,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        icon = {
            Icon(
                Icons.Outlined.DeleteOutline,
                contentDescription = null,
                tint = ObeseRed
            )
        },
        title = {
            Text(target.title, fontWeight = FontWeight.Bold, color = TextPrimary)
        },
        text = {
            Text(target.message, color = TextSecondary, fontSize = 14.sp)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = ObeseRed),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Delete", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
