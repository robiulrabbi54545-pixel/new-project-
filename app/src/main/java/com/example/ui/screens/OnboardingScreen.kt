package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.UnitConversions
import com.example.data.model.ActivityLevel
import com.example.data.model.FitnessGoal
import com.example.data.model.FitnessLevel
import com.example.data.model.UnitSystem
import com.example.data.model.UserProfile
import com.example.ui.components.FitCard
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    existingProfile: UserProfile?,
    onComplete: (
        displayName: String,
        age: Int,
        heightCm: Double,
        currentWeightKg: Double,
        targetWeightKg: Double,
        fitnessLevel: FitnessLevel,
        activityLevel: ActivityLevel,
        fitnessGoal: FitnessGoal,
        preferredWorkoutType: String,
        availableEquipment: String,
        workoutDaysPerWeek: Int,
        unitSystem: UnitSystem
    ) -> Unit,
    onSkip: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var displayName by remember(existingProfile) { mutableStateOf(existingProfile?.displayName ?: "Athlete") }
    var unitSystem by remember { mutableStateOf(existingProfile?.unitSystemEnum ?: UnitSystem.METRIC) }
    var ageText by remember { mutableStateOf((existingProfile?.age ?: 28L).toString()) }
    var heightText by remember { mutableStateOf((existingProfile?.heightCm ?: 172.0).toInt().toString()) }
    var weightText by remember { mutableStateOf((existingProfile?.currentWeightKg ?: 70.0).toString()) }
    var targetWeightText by remember { mutableStateOf((existingProfile?.targetWeightKg ?: 68.0).toString()) }

    var fitnessLevel by remember { mutableStateOf(existingProfile?.fitnessLevelEnum ?: FitnessLevel.BEGINNER) }
    var activityLevel by remember { mutableStateOf(existingProfile?.activityLevelEnum ?: ActivityLevel.MODERATE) }
    var fitnessGoal by remember { mutableStateOf(existingProfile?.fitnessGoalEnum ?: FitnessGoal.STAY_HEALTHY) }

    var preferredWorkout by remember { mutableStateOf(existingProfile?.preferredWorkoutType ?: "Strength") }
    var equipment by remember { mutableStateOf(existingProfile?.availableEquipment ?: "Dumbbells, Bodyweight") }
    var workoutDays by remember { mutableIntStateOf((existingProfile?.workoutDaysPerWeek ?: 3L).toInt()) }

    val workoutTypes = listOf("Strength", "Running", "HIIT", "Home Workout", "Bodybuilding", "Cycling", "Yoga")
    val equipmentOptions = listOf("Bodyweight Only", "Dumbbells & Mat", "Full Gym", "Kettlebells & Bands", "Cardio Bike / Treadmill")

    BackHandler(enabled = step > 0) {
        step--
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "STEP ${step + 1} OF 3",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = when (step) {
                            0 -> "Your Athletic Profile"
                            1 -> "Experience & Goals"
                            else -> "Training Preferences"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text("Skip optional")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { (step + 1) / 3f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (step) {
                    0 -> {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UnitSystem.entries.forEach { unit ->
                                FilterChip(
                                    selected = unitSystem == unit,
                                    onClick = {
                                        if (unitSystem != unit) {
                                            weightText.toDoubleOrNull()?.let { w ->
                                                weightText = if (unit == UnitSystem.IMPERIAL) {
                                                    UnitConversions.kgToLbs(w).toString()
                                                } else {
                                                    UnitConversions.lbsToKg(w).toString()
                                                }
                                            }
                                            targetWeightText.toDoubleOrNull()?.let { tw ->
                                                targetWeightText = if (unit == UnitSystem.IMPERIAL) {
                                                    UnitConversions.kgToLbs(tw).toString()
                                                } else {
                                                    UnitConversions.lbsToKg(tw).toString()
                                                }
                                            }
                                            unitSystem = unit
                                        }
                                    },
                                    label = { Text(unit.label) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = ageText,
                                onValueChange = { ageText = it.filter { c -> c.isDigit() } },
                                label = { Text("Age (optional)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = heightText,
                                onValueChange = { heightText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Height (cm)") },
                                supportingText = if (unitSystem == UnitSystem.IMPERIAL) {
                                    {
                                        val h = heightText.toDoubleOrNull() ?: 172.0
                                        Text("≈ ${UnitConversions.cmToFeetInchesString(h)}")
                                    }
                                } else null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        val weightLabel = if (unitSystem == UnitSystem.IMPERIAL) "Current Weight (lbs)" else "Current Weight (kg)"
                        val targetLabel = if (unitSystem == UnitSystem.IMPERIAL) "Target Weight (lbs)" else "Target Weight (kg)"
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = weightText,
                                onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text(weightLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = targetWeightText,
                                onValueChange = { targetWeightText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text(targetLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    1 -> {
                        Text("Fitness Experience", style = MaterialTheme.typography.titleMedium)
                        FitnessLevel.entries.forEach { lvl ->
                            val selected = fitnessLevel == lvl
                            Surface(
                                onClick = { fitnessLevel = lvl },
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = lvl.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = lvl.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Primary Fitness Goal", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FitnessGoal.entries.forEach { goal ->
                                FilterChip(
                                    selected = fitnessGoal == goal,
                                    onClick = { fitnessGoal = goal },
                                    label = { Text(goal.label) }
                                )
                            }
                        }

                        Text("Daily Activity Level", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ActivityLevel.entries.forEach { act ->
                                FilterChip(
                                    selected = activityLevel == act,
                                    onClick = { activityLevel = act },
                                    label = { Text(act.label) }
                                )
                            }
                        }
                    }

                    else -> {
                        Text("Preferred Workout Type", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            workoutTypes.forEach { type ->
                                FilterChip(
                                    selected = preferredWorkout == type,
                                    onClick = { preferredWorkout = type },
                                    label = { Text(type) }
                                )
                            }
                        }

                        Text("Available Equipment", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            equipmentOptions.forEach { eq ->
                                FilterChip(
                                    selected = equipment == eq,
                                    onClick = { equipment = eq },
                                    label = { Text(eq) }
                                )
                            }
                        }

                        FitCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Weekly Availability: $workoutDays days / week",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Slider(
                                value = workoutDays.toFloat(),
                                onValueChange = { workoutDays = it.roundToInt().coerceIn(1, 7) },
                                valueRange = 1f..7f,
                                steps = 5
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step-- },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Back")
                    }
                }
                Button(
                    onClick = {
                        if (step < 2) {
                            step++
                        } else {
                            val rawW = weightText.toDoubleOrNull() ?: 70.0
                            val rawTW = targetWeightText.toDoubleOrNull() ?: rawW
                            val wKg = if (unitSystem == UnitSystem.IMPERIAL) UnitConversions.lbsToKg(rawW) else rawW
                            val twKg = if (unitSystem == UnitSystem.IMPERIAL) UnitConversions.lbsToKg(rawTW) else rawTW
                            onComplete(
                                displayName.ifBlank { "Athlete" },
                                ageText.toIntOrNull() ?: 28,
                                heightText.toDoubleOrNull() ?: 172.0,
                                wKg,
                                twKg,
                                fitnessLevel,
                                activityLevel,
                                fitnessGoal,
                                preferredWorkout,
                                equipment,
                                workoutDays,
                                unitSystem
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("onboarding_next_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (step < 2) "Continue" else "Launch FitTrack")
                }
            }
            }
        }
    }
}
