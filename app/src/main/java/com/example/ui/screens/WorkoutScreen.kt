package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DateUtils
import com.example.core.UnitConversions
import com.example.data.model.ExerciseCatalogItem
import com.example.data.model.ExerciseEntry
import com.example.data.model.FitTrackCatalog
import com.example.data.model.WorkoutCategory
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FitCard
import com.example.ui.components.FitSegmentedTabs
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SkyCyan
import com.example.ui.viewmodel.ActiveWorkoutSession
import com.example.ui.viewmodel.FitTrackDataBundle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.EventAvailable
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutScreen(
    bundle: FitTrackDataBundle,
    activeWorkout: ActiveWorkoutSession?,
    onStartSession: (title: String, category: WorkoutCategory, exercises: List<ExerciseEntry>) -> Unit,
    onTogglePause: () -> Unit,
    onStartRestTimer: (Int) -> Unit,
    onCancelRestTimer: () -> Unit,
    onUpdateActiveExercises: (List<ExerciseEntry>) -> Unit,
    onUpdateActiveNotesAndDistance: (notes: String, distanceKm: Double) -> Unit,
    onFinishActiveWorkout: (saveAsTemplate: Boolean) -> Unit,
    onDiscardActiveWorkout: () -> Unit,
    onCreateTemplate: (name: String, category: WorkoutCategory, difficulty: String, minutes: Int, exercises: List<ExerciseEntry>) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onLogQuickWorkout: (title: String, category: WorkoutCategory, durationMinutes: Int, caloriesBurned: Int, exercises: List<ExerciseEntry>, distanceKm: Double, notes: String?) -> Unit,
    onDeleteWorkout: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf<WorkoutCategory?>(null) }
    var selectedHistoryDate by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var inspectedExercise by remember { mutableStateOf<ExerciseCatalogItem?>(null) }
    var showCreateCustomDialog by remember { mutableStateOf(false) }
    var showLogPastDialog by remember { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }

    val isImperial = bundle.profile?.isImperial == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (activeWorkout != null) {
            ActiveWorkoutLiveCard(
                session = activeWorkout,
                isImperial = isImperial,
                onTogglePause = onTogglePause,
                onStartRest = onStartRestTimer,
                onCancelRest = onCancelRestTimer,
                onUpdateExercises = onUpdateActiveExercises,
                onUpdateNotesAndDistance = onUpdateActiveNotesAndDistance,
                onFinishClick = { showFinishDialog = true },
                onDiscardClick = onDiscardActiveWorkout,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        FitSegmentedTabs(
            tabs = listOf("Programs", "Library", "History & PRs"),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier.widthIn(max = 760.dp)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Categories", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { showLogPastDialog = true },
                                    modifier = Modifier.testTag("log_past_workout_button")
                                ) {
                                    Text("Log Past")
                                }
                                Button(
                                    onClick = { showCreateCustomDialog = true },
                                    modifier = Modifier.testTag("create_custom_workout_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Custom")
                                }
                            }
                        }
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null },
                                    label = { Text("All") }
                                )
                            }
                            items(WorkoutCategory.entries) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                    label = { Text(cat.label) }
                                )
                            }
                        }
                    }

                    if (bundle.templates.isNotEmpty()) {
                        item { SectionHeader(title = "Your Custom Templates", subtitle = "${bundle.templates.size} saved") }
                        val filteredTemplates = bundle.templates.filter { selectedCategory == null || it.categoryEnum == selectedCategory }
                        items(filteredTemplates, key = { it.id }) { tpl ->
                            FitCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tpl.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${tpl.categoryEnum.label} • ${tpl.difficulty} • ${tpl.exercises.size} exercises",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { onDeleteTemplate(tpl.id) }) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete template")
                                        }
                                        Button(onClick = { onStartSession(tpl.name, tpl.categoryEnum, tpl.exercises) }) {
                                            Text("Start")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { SectionHeader(title = "Structured Programs", subtitle = "Beginner, Intermediate & Advanced") }
                    val programs = FitTrackCatalog.programs.filter { selectedCategory == null || it.category == selectedCategory }
                    items(programs, key = { it.id }) { prog ->
                        FitCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${prog.difficulty} • ${prog.estimatedMinutes} MIN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Text(prog.category.label, style = MaterialTheme.typography.labelMedium, color = SkyCyan)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(prog.name, style = MaterialTheme.typography.titleLarge)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(prog.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${prog.exercises.size} exercises",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(onClick = { onStartSession(prog.name, prog.category, prog.exercises) }) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Start Session")
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Search exercises or muscle group") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    val filteredExercises = FitTrackCatalog.exercises.filter {
                        searchQuery.isBlank() ||
                            it.name.contains(searchQuery, ignoreCase = true) ||
                            it.muscleGroup.contains(searchQuery, ignoreCase = true) ||
                            it.category.label.contains(searchQuery, ignoreCase = true)
                    }
                    items(filteredExercises, key = { it.id }) { ex ->
                        FitCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { inspectedExercise = ex }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ex.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${ex.muscleGroup} • ${ex.equipment} • ${ex.difficulty}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = {
                                    onStartSession(
                                        ex.name,
                                        ex.category,
                                        listOf(ExerciseEntry(ex.name, ex.muscleGroup, ex.defaultSets.toLong(), ex.defaultReps.toLong(), ex.defaultWeightKg))
                                    )
                                }) {
                                    Text("Quick Start")
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (bundle.personalRecords.isNotEmpty()) {
                        item { SectionHeader(title = "Personal Records", subtitle = "Best lifted weight & set volume") }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(bundle.personalRecords, key = { it.exerciseName }) { pr ->
                                    FitCard(modifier = Modifier.width(190.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("PR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(pr.exerciseName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = UnitConversions.formatWeight(pr.bestWeightKg, isImperial),
                                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily)
                                        )
                                        Text(pr.dateKey, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader(
                            title = "Workout Calendar & History",
                            subtitle = "${bundle.workouts.size} completed sessions",
                            actionLabel = "Log Workout",
                            onActionClick = { showLogPastDialog = true }
                        )
                    }

                    item {
                        val last14Keys = DateUtils.lastNDaysKeys(14)
                        val workoutDates = bundle.workouts.map { it.dateKey }.toSet()
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedHistoryDate == null,
                                    onClick = { selectedHistoryDate = null },
                                    label = { Text("All Days") }
                                )
                            }
                            items(last14Keys.reversed()) { dateKey ->
                                val hasWorkout = dateKey in workoutDates
                                val isSelected = selectedHistoryDate == dateKey
                                Surface(
                                    onClick = {
                                        selectedHistoryDate = if (isSelected) null else dateKey
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        hasWorkout -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (hasWorkout || isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = DateUtils.dayShortLabel(dateKey),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = dateKey.takeLast(2),
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                                        hasWorkout -> MaterialTheme.colorScheme.primary
                                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                                    }
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val displayedWorkouts = if (selectedHistoryDate == null) {
                        bundle.workouts
                    } else {
                        bundle.workouts.filter { it.dateKey == selectedHistoryDate }
                    }

                    if (displayedWorkouts.isEmpty()) {
                        item {
                            FitCard(modifier = Modifier.fillMaxWidth()) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_empty_workout),
                                        contentDescription = "Empty workout log",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(150.dp)
                                            .clip(RoundedCornerShape(14.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = if (selectedHistoryDate != null) "No workouts on $selectedHistoryDate" else "No completed workouts yet",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        "Pick any program, start a live session, or log a completed workout.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TextButton(onClick = { showLogPastDialog = true }) {
                                        Icon(Icons.Filled.EventAvailable, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Log Completed Workout")
                                    }
                                }
                            }
                        }
                    } else {
                        items(displayedWorkouts, key = { it.id }) { w ->
                            FitCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(w.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${w.dateKey} • ${w.categoryEnum.label} • ${w.durationSeconds / 60}m • ${w.caloriesBurned} kcal",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        val metaLine = buildString {
                                            if (w.totalVolumeKg > 0) {
                                                append("Volume: ${UnitConversions.formatWeight(w.totalVolumeKg, isImperial)} (${w.totalSets} sets)")
                                            }
                                            if (w.distanceKm > 0) {
                                                if (isNotEmpty()) append(" • ")
                                                append(UnitConversions.formatDistance(w.distanceKm, isImperial))
                                            }
                                        }
                                        if (metaLine.isNotBlank()) {
                                            Text(
                                                text = metaLine,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SkyCyan
                                            )
                                        }
                                        if (!w.notes.isNullOrBlank()) {
                                            Text(w.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteWorkout(w.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete workout")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedExercise?.let { ex ->
        val historyCount = bundle.workouts.count { w -> w.exercises.any { it.name.equals(ex.name, ignoreCase = true) } }
        AlertDialog(
            onDismissRequest = { inspectedExercise = null },
            title = { Text(ex.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${ex.muscleGroup} • ${ex.equipment} • ${ex.difficulty}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    ex.instructions.forEachIndexed { i, step ->
                        Text("${i + 1}. $step", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        text = "Logged in $historyCount of your past workouts",
                        style = MaterialTheme.typography.labelSmall,
                        color = SkyCyan
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onStartSession(
                        ex.name,
                        ex.category,
                        listOf(ExerciseEntry(ex.name, ex.muscleGroup, ex.defaultSets.toLong(), ex.defaultReps.toLong(), ex.defaultWeightKg))
                    )
                    inspectedExercise = null
                }) { Text("Start Exercise") }
            },
            dismissButton = { TextButton(onClick = { inspectedExercise = null }) { Text("Close") } }
        )
    }

    if (showCreateCustomDialog) {
        CreateCustomWorkoutDialog(
            onDismiss = { showCreateCustomDialog = false },
            onStartNow = { name, cat, exercises ->
                onStartSession(name, cat, exercises)
                showCreateCustomDialog = false
            },
            onSaveTemplate = { name, cat, diff, mins, exercises ->
                onCreateTemplate(name, cat, diff, mins, exercises)
                showCreateCustomDialog = false
            }
        )
    }

    if (showLogPastDialog) {
        LogPastWorkoutDialog(
            isImperial = isImperial,
            onDismiss = { showLogPastDialog = false },
            onSave = { title, cat, mins, cals, distKm, notes ->
                onLogQuickWorkout(title, cat, mins, cals, emptyList(), distKm, notes)
                showLogPastDialog = false
            }
        )
    }

    if (showFinishDialog && activeWorkout != null) {
        var saveTpl by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            title = { Text("Finish Workout?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Session: ${activeWorkout.title}")
                    Text("Duration: ${DateUtils.formatSecondsAsClock(activeWorkout.elapsedSeconds)}")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = saveTpl, onCheckedChange = { saveTpl = it })
                        Text("Save as reusable template", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onFinishActiveWorkout(saveTpl)
                    showFinishDialog = false
                }) { Text("Save Workout") }
            },
            dismissButton = { TextButton(onClick = { showFinishDialog = false }) { Text("Keep Training") } }
        )
    }
}

@Composable
private fun ActiveWorkoutLiveCard(
    session: ActiveWorkoutSession,
    isImperial: Boolean,
    onTogglePause: () -> Unit,
    onStartRest: (Int) -> Unit,
    onCancelRest: () -> Unit,
    onUpdateExercises: (List<ExerciseEntry>) -> Unit,
    onUpdateNotesAndDistance: (notes: String, distanceKm: Double) -> Unit,
    onFinishClick: () -> Unit,
    onDiscardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(true) }
    FitCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
        borderColor = MaterialTheme.colorScheme.primary
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("LIVE SESSION • ${session.category.label.uppercase()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(session.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                text = DateUtils.formatSecondsAsClock(session.elapsedSeconds),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = onTogglePause, modifier = Modifier.weight(1f)) {
                Icon(if (session.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (session.isRunning) "Pause" else "Resume")
            }
            Button(
                onClick = onFinishClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("finish_workout_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Finish")
            }
            IconButton(onClick = onDiscardClick) {
                Icon(Icons.Filled.Stop, contentDescription = "Discard workout", tint = CoralFlame)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (session.isResting) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SkyCyan.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = SkyCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Rest: ${session.restSecondsRemaining}s",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = SkyCyan
                        )
                        TextButton(onClick = onCancelRest) { Text("Skip") }
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(45, 60, 90).forEach { sec ->
                        OutlinedButton(onClick = { onStartRest(sec) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                            Text("Rest ${sec}s", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "Hide Sets" else "Edit Sets")
            }
        }

        if (expanded) {
            Spacer(modifier = Modifier.height(8.dp))
            val weightStepKg = if (isImperial) 2.26796 else 2.5
            session.exercises.forEachIndexed { idx, ex ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = ex.name,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${ex.sets}x${ex.reps} • ${if (ex.weightKg > 0) UnitConversions.formatWeight(ex.weightKg, isImperial) else "BW"}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = SkyCyan
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                val updated = session.exercises.toMutableList()
                                updated[idx] = ex.copy(sets = (ex.sets - 1L).coerceAtLeast(1L))
                                onUpdateExercises(updated)
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) { Text("-Set") }
                        TextButton(
                            onClick = {
                                val updated = session.exercises.toMutableList()
                                updated[idx] = ex.copy(sets = (ex.sets + 1L).coerceAtMost(20L))
                                onUpdateExercises(updated)
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) { Text("+Set") }
                        TextButton(
                            onClick = {
                                val updated = session.exercises.toMutableList()
                                updated[idx] = ex.copy(reps = (ex.reps - 1L).coerceAtLeast(1L))
                                onUpdateExercises(updated)
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) { Text("-Rep") }
                        TextButton(
                            onClick = {
                                val updated = session.exercises.toMutableList()
                                updated[idx] = ex.copy(reps = (ex.reps + 1L).coerceAtMost(100L))
                                onUpdateExercises(updated)
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) { Text("+Rep") }
                        TextButton(
                            onClick = {
                                val updated = session.exercises.toMutableList()
                                updated[idx] = ex.copy(weightKg = (ex.weightKg - weightStepKg).coerceAtLeast(0.0))
                                onUpdateExercises(updated)
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) { Text(if (isImperial) "-5lb" else "-2.5") }
                        TextButton(
                            onClick = {
                                val updated = session.exercises.toMutableList()
                                updated[idx] = ex.copy(weightKg = (ex.weightKg + weightStepKg).coerceAtMost(500.0))
                                onUpdateExercises(updated)
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) { Text(if (isImperial) "+5lb" else "+2.5") }
                    }
                }
            }

            var distText by remember(session.distanceKm) {
                mutableStateOf(
                    if (session.distanceKm <= 0.0) ""
                    else {
                        val v = if (isImperial) UnitConversions.kmToMiles(session.distanceKm) else session.distanceKm
                        String.format(Locale.US, "%.2f", v)
                    }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = distText,
                    onValueChange = { raw ->
                        val clean = raw.filter { c -> c.isDigit() || c == '.' }
                        distText = clean
                        val v = clean.toDoubleOrNull() ?: 0.0
                        val km = if (isImperial) v / 0.621371 else v
                        onUpdateNotesAndDistance(session.notes, km)
                    },
                    label = { Text(if (isImperial) "Dist (mi)" else "Dist (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.36f)
                )
                OutlinedTextField(
                    value = session.notes,
                    onValueChange = { onUpdateNotesAndDistance(it, session.distanceKm) },
                    label = { Text("Workout notes") },
                    singleLine = true,
                    modifier = Modifier.weight(0.64f)
                )
            }
        }
    }
}

@Composable
private fun CreateCustomWorkoutDialog(
    onDismiss: () -> Unit,
    onStartNow: (name: String, category: WorkoutCategory, exercises: List<ExerciseEntry>) -> Unit,
    onSaveTemplate: (name: String, category: WorkoutCategory, difficulty: String, minutes: Int, exercises: List<ExerciseEntry>) -> Unit
) {
    var name by remember { mutableStateOf("My Custom Session") }
    var category by remember { mutableStateOf(WorkoutCategory.STRENGTH) }
    var exName by remember { mutableStateOf("") }
    var setsText by remember { mutableStateOf("3") }
    var repsText by remember { mutableStateOf("10") }
    var weightText by remember { mutableStateOf("20") }
    val exercises = remember { mutableStateListOf(ExerciseEntry("Dumbbell Goblet Squat", "Legs", 3, 12, 16.0)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom Workout") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Workout Name") }, singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(WorkoutCategory.entries) { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = exName,
                        onValueChange = { exName = it },
                        label = { Text("Add exercise") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        if (exName.isNotBlank()) {
                            exercises.add(
                                ExerciseEntry(
                                    name = exName.trim(),
                                    muscleGroup = category.label,
                                    sets = setsText.toLongOrNull() ?: 3L,
                                    reps = repsText.toLongOrNull() ?: 10L,
                                    weightKg = weightText.toDoubleOrNull() ?: 0.0
                                )
                            )
                            exName = ""
                        }
                    }) { Text("Add") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = setsText, onValueChange = { setsText = it.filter { c -> c.isDigit() } }, label = { Text("Sets") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = repsText, onValueChange = { repsText = it.filter { c -> c.isDigit() } }, label = { Text("Reps") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = weightText, onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("kg") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                Text("Exercises (${exercises.size}): ${exercises.joinToString { it.name }}", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = {
                    if (exercises.isNotEmpty()) {
                        onSaveTemplate(name, category, "INTERMEDIATE", 40, exercises.toList())
                    }
                }) { Text("Save Template") }
                Button(onClick = {
                    if (exercises.isNotEmpty()) {
                        onStartNow(name, category, exercises.toList())
                    }
                }) { Text("Start Now") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun LogPastWorkoutDialog(
    isImperial: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, category: WorkoutCategory, durationMinutes: Int, caloriesBurned: Int, distanceKm: Double, notes: String?) -> Unit
) {
    var title by remember { mutableStateOf("Strength Training") }
    var category by remember { mutableStateOf(WorkoutCategory.STRENGTH) }
    var minutesText by remember { mutableStateOf("45") }
    var caloriesText by remember { mutableStateOf("320") }
    var distText by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }
    val distLabel = if (isImperial) "Distance (mi)" else "Distance (km)"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Completed Workout") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Workout Title") },
                    singleLine = true
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(WorkoutCategory.entries) { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { minutesText = it.filter { c -> c.isDigit() } },
                        label = { Text("Minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = caloriesText,
                        onValueChange = { caloriesText = it.filter { c -> c.isDigit() } },
                        label = { Text("Calories") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = distText,
                    onValueChange = { distText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text(distLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val rawDist = distText.toDoubleOrNull() ?: 0.0
                val km = if (isImperial) rawDist / 0.621371 else rawDist
                onSave(
                    title.ifBlank { category.label },
                    category,
                    minutesText.toIntOrNull()?.coerceIn(1, 600) ?: 30,
                    caloriesText.toIntOrNull()?.coerceIn(10, 5000) ?: 220,
                    km.coerceIn(0.0, 500.0),
                    notes.ifBlank { null }
                )
            }) { Text("Save Workout") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
