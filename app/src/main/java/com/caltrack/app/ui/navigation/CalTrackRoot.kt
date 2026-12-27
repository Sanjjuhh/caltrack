package com.caltrack.app.ui.navigation

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.caltrack.app.ui.CalTrackViewModel
import com.caltrack.app.ui.screens.AddMealDialog
import com.caltrack.app.ui.screens.ConfirmDeleteDialog
import com.caltrack.app.ui.screens.EditMealDialog
import com.caltrack.app.ui.screens.EditWeightDialog
import com.caltrack.app.ui.screens.HistoryScreen
import com.caltrack.app.ui.screens.LogWeightDialog
import com.caltrack.app.ui.screens.ProfileScreen
import com.caltrack.app.ui.screens.SnapLogScreen
import com.caltrack.app.ui.screens.TodayScreen
import com.caltrack.app.ui.theme.GreenPrimary
import com.caltrack.app.ui.theme.PageBackground
import com.caltrack.app.ui.theme.TextMuted
import com.caltrack.app.util.ImageStore

private data class Dest(val route: String, val label: String, val icon: ImageVector)

private val destinations = listOf(
    Dest("today", "Today", Icons.Outlined.Today),
    Dest("snap", "Snap & Log", Icons.Outlined.CameraAlt),
    Dest("history", "History", Icons.Outlined.History),
    Dest("profile", "Profile", Icons.Outlined.Person)
)

@Composable
fun CalTrackRoot(viewModel: CalTrackViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }

    val repeatWithFeedback = { meal: com.caltrack.app.data.local.entity.MealEntity ->
        viewModel.repeatMeal(meal) { message ->
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    fun goSnap() {
        navController.navigate("snap") {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val analyzeLauncher = { uri: Uri ->
        goSnap()
        viewModel.prepareImageAnalysis(uri.toString())
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    ImageStore.persistJpeg(context, uri)
                }
            }.onSuccess { (stored, bytes) ->
                viewModel.analyzeImage(stored, bytes)
            }.onFailure {
                viewModel.onImageError(it.message ?: "Could not read that image")
            }
        }
    }

    val takePicture = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCaptureUri
        if (success && uri != null) analyzeLauncher(uri)
    }

    val pickGallery = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) analyzeLauncher(uri)
    }

    val cameraPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = ImageStore.createCaptureUri(context)
            pendingCaptureUri = uri
            takePicture.launch(uri)
        }
    }

    fun launchCamera() {
        cameraPermission.launch(Manifest.permission.CAMERA)
    }

    Scaffold(
        containerColor = PageBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                val current = navController.currentBackStackEntryAsState().value?.destination?.route
                destinations.forEach { dest ->
                    NavigationBarItem(
                        selected = current == dest.route,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = GreenPrimary,
                            selectedTextColor = GreenPrimary,
                            indicatorColor = Color(0xFFE8F9EE),
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        )
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "today",
            modifier = Modifier.padding(padding)
        ) {
            composable("today") {
                TodayScreen(
                    state = state,
                    onTakePhoto = { launchCamera() },
                    onUpload = { pickGallery.launch("image/*") },
                    onQuickAdd = viewModel::openAddMeal,
                    onLogWeight = { viewModel.openWeightDialog() },
                    onEditGoals = {
                        navController.navigate("profile") {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onRepeatMeal = repeatWithFeedback,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onEditMeal = viewModel::openEditMeal,
                    onDeleteMeal = viewModel::requestDeleteMeal
                )
            }
            composable("snap") {
                SnapLogScreen(
                    snap = state.snap,
                    onTakePhoto = { launchCamera() },
                    onGallery = { pickGallery.launch("image/*") },
                    onManualEntry = viewModel::openAddMeal,
                    onTitleChange = viewModel::updateSnapTitle,
                    onMealType = viewModel::updateSnapMealType,
                    onTimeChange = viewModel::updateSnapTime,
                    onCalories = viewModel::updateSnapCalories,
                    onProtein = viewModel::updateSnapProtein,
                    onCarbs = viewModel::updateSnapCarbs,
                    onFats = viewModel::updateSnapFats,
                    onRetry = viewModel::retryAnalysis,
                    onSave = {
                        viewModel.saveSnap {
                            navController.navigate("today") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    onCancel = {
                        viewModel.resetSnap()
                        navController.navigate("today") {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
            composable("history") {
                HistoryScreen(
                    state = state,
                    onViewModeChange = viewModel::setHistoryViewMode,
                    onShiftWeek = viewModel::shiftWeek,
                    onShiftMonth = viewModel::shiftMonth,
                    onSelectReportDate = viewModel::selectReportDate,
                    onToggleDay = viewModel::toggleHistoryDay,
                    onLogWeight = { viewModel.openWeightDialog() },
                    onRepeatMeal = repeatWithFeedback,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onEditMeal = viewModel::openEditMeal,
                    onDeleteMeal = viewModel::requestDeleteMeal,
                    onEditWeight = viewModel::openEditWeight,
                    onDeleteWeight = viewModel::requestDeleteWeight
                )
            }
            composable("profile") {
                ProfileScreen(
                    state = state,
                    onHeight = viewModel::updateProfileHeight,
                    onWeight = viewModel::updateProfileWeight,
                    onAge = viewModel::updateProfileAge,
                    onSex = viewModel::updateProfileSex,
                    onCalorieGoal = viewModel::updateProfileCalorieGoal,
                    onProteinGoal = viewModel::updateProfileProteinGoal,
                    onCarbsGoal = viewModel::updateProfileCarbsGoal,
                    onFatsGoal = viewModel::updateProfileFatsGoal,
                    onSave = viewModel::saveProfile
                )
            }
        }
    }

    if (state.showWeightDialog) {
        LogWeightDialog(
            value = state.weightDialogValue,
            error = state.weightDialogError,
            onValueChange = viewModel::updateWeightDialogValue,
            onConfirm = viewModel::confirmWeightLog,
            onDismiss = viewModel::closeWeightDialog
        )
    }

    state.addMealDraft?.let { draft ->
        AddMealDialog(
            draft = draft,
            onTitleChange = viewModel::updateAddMealTitle,
            onEstimate = viewModel::estimateAddMealFromText,
            onMealTypeChange = viewModel::updateAddMealType,
            onDateSelected = viewModel::updateAddMealDate,
            onCaloriesChange = viewModel::updateAddMealCalories,
            onProteinChange = viewModel::updateAddMealProtein,
            onCarbsChange = viewModel::updateAddMealCarbs,
            onFatsChange = viewModel::updateAddMealFats,
            onConfirm = viewModel::saveAddedMeal,
            onDismiss = viewModel::closeAddMeal
        )
    }

    state.editMealDraft?.let { draft ->
        EditMealDialog(
            draft = draft,
            onTitleChange = viewModel::updateEditMealTitle,
            onMealTypeChange = viewModel::updateEditMealType,
            onCaloriesChange = viewModel::updateEditMealCalories,
            onProteinChange = viewModel::updateEditMealProtein,
            onCarbsChange = viewModel::updateEditMealCarbs,
            onFatsChange = viewModel::updateEditMealFats,
            onDelete = { viewModel.requestDeleteMeal(draft.meal) },
            onConfirm = viewModel::saveEditedMeal,
            onDismiss = viewModel::closeEditMeal
        )
    }

    state.editWeightDraft?.let { draft ->
        EditWeightDialog(
            draft = draft,
            onValueChange = viewModel::updateEditWeightValue,
            onDelete = { viewModel.requestDeleteWeight(draft.entry) },
            onConfirm = viewModel::saveEditedWeight,
            onDismiss = viewModel::closeEditWeight
        )
    }

    state.deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            target = target,
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDeleteConfirmation
        )
    }
}
