package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CoachChatMessage
import com.example.data.model.CoachMode
import com.example.data.model.ExerciseEntry
import com.example.data.model.FitnessGoal
import com.example.data.model.FitnessLevel
import com.example.data.model.GeneratedWorkoutPlan
import com.example.data.model.WorkoutCategory
import com.example.ui.components.FitCard
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.VioletSleep
import com.example.ui.viewmodel.AiAdviceUiState
import com.example.ui.viewmodel.AiChatUiState
import com.example.ui.viewmodel.AiPlanUiState
import androidx.compose.material.icons.filled.TrendingUp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiCoachScreen(
    selectedMode: CoachMode,
    fitnessLevel: FitnessLevel,
    fitnessGoal: FitnessGoal,
    workoutDaysPerWeek: Int,
    messages: List<CoachChatMessage>,
    chatState: AiChatUiState,
    planState: AiPlanUiState,
    adviceState: AiAdviceUiState,
    onSelectMode: (CoachMode) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onGeneratePlan: (String) -> Unit,
    onGenerateProgressAdvice: () -> Unit,
    onStartGeneratedPlan: (title: String, category: WorkoutCategory, exercises: List<ExerciseEntry>) -> Unit,
    onSavePlanTemplate: (GeneratedWorkoutPlan) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var showPlanFocusDialog by remember { mutableStateOf(false) }
    val quickPrompts = listOf(
        "Analyze my progress this week",
        "Suggest a recovery & mobility day",
        "Explain proper squat bracing",
        "Build a balanced high-protein meal day"
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Coach Header Card
            FitCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ai_coach_avatar),
                        contentDescription = "FitTrack AI Coach",
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FitTrack AI Coach",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = selectedMode.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (messages.isNotEmpty()) {
                            IconButton(onClick = onClearChat) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = "Clear chat history"
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Calibrated for ${fitnessLevel.label} • ${fitnessGoal.label} • ${workoutDaysPerWeek}d/wk",
                        style = MaterialTheme.typography.labelMedium,
                        color = SkyCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showPlanFocusDialog = true },
                        enabled = planState !is AiPlanUiState.Loading,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("generate_ai_plan_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI Workout Plan")
                    }
                    OutlinedButton(
                        onClick = onGenerateProgressAdvice,
                        enabled = adviceState !is AiAdviceUiState.Loading,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("generate_progress_suggestions_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Progress Advice")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Guidance adapts to your ${fitnessLevel.label} profile and live FitTrack metrics. Not medical advice.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 5 Coaching Modes
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CoachMode.entries) { mode ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = { onSelectMode(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Structured Plan Card
                when (planState) {
                    AiPlanUiState.Idle -> Unit
                    AiPlanUiState.Loading -> {
                        item {
                            FitCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Generating personalized structured workout plan...")
                                }
                            }
                        }
                    }
                    is AiPlanUiState.Error -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = planState.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                    is AiPlanUiState.Success -> {
                        item {
                            val plan = planState.plan
                            FitCard(
                                modifier = Modifier.fillMaxWidth(),
                                borderColor = MaterialTheme.colorScheme.primary
                            ) {
                                Text("AI WORKOUT PLAN • ${plan.targetLevel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(plan.planTitle, style = MaterialTheme.typography.titleLarge)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(plan.focusSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(8.dp))
                                plan.exercises.forEach { ex ->
                                    Text(
                                        text = "• ${ex.name} — ${ex.sets}x${ex.reps}" + if (ex.weightKg > 0) " (${ex.weightKg}kg)" else "",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(plan.safetyNote, style = MaterialTheme.typography.labelSmall, color = SkyCyan)
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onSavePlanTemplate(plan) }, modifier = Modifier.weight(1f)) {
                                        Text("Save Template")
                                    }
                                    Button(
                                        onClick = {
                                            val inferredCat = WorkoutCategory.entries.firstOrNull {
                                                plan.planTitle.contains(it.label, ignoreCase = true)
                                            } ?: WorkoutCategory.STRENGTH
                                            onStartGeneratedPlan(plan.planTitle, inferredCat, plan.exercises)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Start Now")
                                    }
                                }
                            }
                        }
                    }
                }

                // AI Progress Suggestions Card
                when (adviceState) {
                    AiAdviceUiState.Idle -> Unit
                    AiAdviceUiState.Loading -> {
                        item {
                            FitCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Analyzing your ${fitnessLevel.label} training, nutrition, and recovery...")
                                }
                            }
                        }
                    }
                    is AiAdviceUiState.Error -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = adviceState.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                    is AiAdviceUiState.Success -> {
                        item {
                            val advice = adviceState.advice
                            FitCard(
                                modifier = Modifier.fillMaxWidth(),
                                borderColor = SkyCyan
                            ) {
                                Text(
                                    text = "AI PROGRESS SUGGESTIONS • ${fitnessLevel.label.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SkyCyan
                                )
                                Text(advice.readinessTitle, style = MaterialTheme.typography.titleLarge)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = advice.fitnessLevelAdaptedNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                advice.suggestions.forEach { item ->
                                    val areaColor = when {
                                        item.area.contains("Recovery", ignoreCase = true) -> VioletSleep
                                        item.area.contains("Nutrition", ignoreCase = true) -> CoralFlame
                                        item.area.contains("Consistency", ignoreCase = true) -> EmeraldSuccess
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = "${item.area.uppercase()} • ${item.headline}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = areaColor
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(item.actionStep, style = MaterialTheme.typography.bodySmall)
                                            Text(
                                                text = item.rationale,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = EmeraldSuccess.copy(alpha = 0.14f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Next 7-Day Target: ${advice.nextWeekTarget}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldSuccess,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (messages.isEmpty()) {
                    item {
                        Text(
                            text = "Quick Coaching Prompts",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(quickPrompts) { prompt ->
                                AssistChip(
                                    onClick = { onSendMessage(prompt) },
                                    label = { Text(prompt) }
                                )
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isFromUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (msg.isFromUser) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.widthIn(max = 520.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = if (msg.isFromUser) "You" else msg.mode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (msg.isFromUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isFromUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                when (chatState) {
                    AiChatUiState.Loading -> {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("${selectedMode.label} is thinking...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    is AiChatUiState.Streaming -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = chatState.partialText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                    is AiChatUiState.Error -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = chatState.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                    else -> Unit
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask ${selectedMode.label}...") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_coach_input"),
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank() && chatState !is AiChatUiState.Loading && chatState !is AiChatUiState.Streaming) {
                            val msg = inputText
                            inputText = ""
                            onSendMessage(msg)
                        }
                    },
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("ai_coach_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send to AI Coach",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }

    if (showPlanFocusDialog) {
        var focusText by remember { mutableStateOf("Balanced workout for ${selectedMode.label}") }
        val presets = listOf(
            "Balanced Full-Body",
            "Upper Body Strength",
            "Legs & Core Power",
            "HIIT Conditioning",
            "Mobility & Recovery"
        )
        AlertDialog(
            onDismissRequest = { showPlanFocusDialog = false },
            title = { Text("Generate AI Workout Plan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            FilterChip(
                                selected = focusText.equals(preset, ignoreCase = true),
                                onClick = { focusText = preset },
                                label = { Text(preset) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = focusText,
                        onValueChange = { focusText = it },
                        label = { Text("Custom focus or goal") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onGeneratePlan(focusText.ifBlank { "Balanced workout for ${selectedMode.label}" })
                    showPlanFocusDialog = false
                }) { Text("Generate Plan") }
            },
            dismissButton = { TextButton(onClick = { showPlanFocusDialog = false }) { Text("Cancel") } }
        )
    }
}
