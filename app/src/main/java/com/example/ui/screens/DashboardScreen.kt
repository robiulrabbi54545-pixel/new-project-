package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.core.UnitConversions
import com.example.ui.components.ActivityRingsCanvas
import com.example.ui.components.BarChartCanvas
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FitCard
import com.example.ui.components.MetricBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StackedMacroBar
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.VioletSleep
import com.example.ui.viewmodel.FitTrackDataBundle
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    bundle: FitTrackDataBundle,
    onStartWorkoutClick: () -> Unit,
    onQuickAddWater: (Int) -> Unit,
    onNavigateToActivity: () -> Unit,
    onNavigateToWorkout: () -> Unit,
    onNavigateToNutrition: () -> Unit,
    onNavigateToProgress: () -> Unit,
    onNavigateToCoach: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val profile = bundle.profile
    val isImperial = profile?.isImperial == true
    val stepGoal = (profile?.dailyStepGoal ?: 10000L).toFloat().coerceAtLeast(1f)
    val burnGoal = (profile?.dailyBurnGoal ?: 500L).toFloat().coerceAtLeast(1f)
    val activeMinGoal = 45f
    val waterGoal = (profile?.dailyWaterGoalMl ?: 2500L).toInt().coerceAtLeast(500)
    val calGoal = (profile?.dailyCalorieGoal ?: 2200L).toInt().coerceAtLeast(800)

    val stepsProg = (bundle.todaySteps / stepGoal).coerceIn(0f, 1.25f)
    val burnProg = (bundle.todayCaloriesBurned / burnGoal).coerceIn(0f, 1.25f)
    val minsProg = (bundle.todayActiveMinutes / activeMinGoal).coerceIn(0f, 1.25f)
    val overallGoalPct = (((stepsProg.coerceAtMost(1f) + burnProg.coerceAtMost(1f) + minsProg.coerceAtMost(1f)) / 3f) * 100f).roundToInt()

    val unreadCount = bundle.notifications.count { !it.readFlag }

    val last7Keys = DateUtils.lastNDaysKeys(7)
    val weeklyActiveValues = last7Keys.map { key ->
        val actMins = bundle.activityRecords.firstOrNull { it.dateKey == key }?.activeMinutes?.toFloat() ?: 0f
        val workoutMins = bundle.workouts.filter { it.dateKey == key }.sumOf { it.durationSeconds } / 60f
        actMins + workoutMins
    }
    val weeklyLabels = last7Keys.map { DateUtils.dayInitialLabel(it) }

    val motivationalMessage = when {
        overallGoalPct >= 100 -> "All daily rings closed — elite consistency today!"
        bundle.todayWorkouts.isNotEmpty() -> "Great training session logged. Stay hydrated and hit your protein target."
        bundle.todaySteps >= 5000 -> "Strong momentum! Keep moving to close your step and burn rings."
        else -> "Every rep and step counts. Start a quick session or log your meals to build momentum."
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = DateUtils.formattedTodayHeader().uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${DateUtils.greetingForCurrentHour()}, ${profile?.displayName?.split(" ")?.firstOrNull() ?: "Athlete"}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CoralFlame.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = "Streak",
                                    tint = CoralFlame,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${bundle.currentStreakDays}d",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoralFlame
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("dashboard_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge { Text(unreadCount.coerceAtMost(9).toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = "Notifications"
                                )
                            }
                        }
                    }
                }
            }

            // Hero Daily Activity Rings Card
            item {
                FitCard(
                    modifier = Modifier.fillMaxWidth(),
                    highlightGlow = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ActivityRingsCanvas(
                            stepsProgress = stepsProg,
                            burnProgress = burnProg,
                            activeMinutesProgress = minsProg,
                            centerTitle = "$overallGoalPct%",
                            centerSubtitle = "Daily Goal"
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RingLegendRow(
                                label = "Steps",
                                value = "${bundle.todaySteps} / ${stepGoal.toInt()}",
                                color = MaterialTheme.colorScheme.primary
                            )
                            RingLegendRow(
                                label = "Burned",
                                value = "${bundle.todayCaloriesBurned} / ${burnGoal.toInt()} kcal",
                                color = CoralFlame
                            )
                            RingLegendRow(
                                label = "Active",
                                value = "${bundle.todayActiveMinutes} / ${activeMinGoal.toInt()} min",
                                color = SkyCyan
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = motivationalMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // Quick Actions Row
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        QuickActionPill(
                            icon = Icons.Filled.PlayArrow,
                            label = "Start Workout",
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = onStartWorkoutClick,
                            testTag = "quick_start_workout"
                        )
                    }
                    item {
                        QuickActionPill(
                            icon = Icons.Filled.WaterDrop,
                            label = "+250 ml Water",
                            accent = SkyCyan,
                            onClick = { onQuickAddWater(250) },
                            testTag = "quick_add_water"
                        )
                    }
                    item {
                        QuickActionPill(
                            icon = Icons.Filled.Restaurant,
                            label = "Log Meal",
                            accent = CoralFlame,
                            onClick = onNavigateToNutrition,
                            testTag = "quick_log_meal"
                        )
                    }
                    item {
                        QuickActionPill(
                            icon = Icons.Filled.AutoAwesome,
                            label = "AI Trainer (${profile?.fitnessLevelEnum?.label ?: "Beginner"})",
                            accent = VioletSleep,
                            onClick = onNavigateToCoach,
                            testTag = "quick_ask_coach"
                        )
                    }
                }
            }

            // Today's Core Telemetry Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricBadge(
                            icon = Icons.Filled.DirectionsWalk,
                            label = "Distance",
                            value = UnitConversions.formatDistance(bundle.todayDistanceKm, isImperial),
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToActivity
                        )
                        MetricBadge(
                            icon = Icons.Filled.Timer,
                            label = "Workout Time",
                            value = "${bundle.todayWorkoutMinutes} min",
                            accentColor = CoralFlame,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToWorkout
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricBadge(
                            icon = Icons.Filled.WaterDrop,
                            label = "Hydration",
                            value = "${bundle.todayWaterMl} / $waterGoal ml",
                            accentColor = SkyCyan,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToActivity
                        )
                        MetricBadge(
                            icon = Icons.Filled.Bedtime,
                            label = "Last Sleep",
                            value = bundle.todaySleep?.let { "${it.durationHours}h" }
                                ?: bundle.sleepLogs.firstOrNull()?.let { "${it.durationHours}h" }
                                ?: "Not logged",
                            accentColor = VioletSleep,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToActivity
                        )
                    }
                }
            }

            // Daily Calorie & Macro Summary
            item {
                FitCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onNavigateToNutrition
                ) {
                    SectionHeader(
                        title = "Daily Calorie Summary",
                        subtitle = "${bundle.todayCaloriesConsumed} consumed • ${bundle.todayCaloriesBurned} burned",
                        actionLabel = "Track",
                        onActionClick = onNavigateToNutrition
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val calProgress = (bundle.todayCaloriesConsumed.toFloat() / calGoal).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { calProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = CoralFlame
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${(calGoal - bundle.todayCaloriesConsumed).coerceAtLeast(0)} kcal remaining",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Goal: $calGoal kcal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    StackedMacroBar(
                        proteinG = bundle.todayProteinG,
                        carbsG = bundle.todayCarbsG,
                        fatG = bundle.todayFatG
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MacroPill("Protein", "${bundle.todayProteinG.roundToInt()}g", "${profile?.dailyProteinGoalG ?: 140}g", MaterialTheme.colorScheme.primary)
                        MacroPill("Carbs", "${bundle.todayCarbsG.roundToInt()}g", "${profile?.dailyCarbsGoalG ?: 230}g", SkyCyan)
                        MacroPill("Fats", "${bundle.todayFatG.roundToInt()}g", "${profile?.dailyFatGoalG ?: 70}g", CoralFlame)
                    }
                }
            }

            // Weekly Activity Graph
            item {
                FitCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onNavigateToActivity
                ) {
                    SectionHeader(
                        title = "Weekly Active Minutes",
                        subtitle = "Last 7 days • Streak: ${bundle.currentStreakDays}d",
                        actionLabel = "Details",
                        onActionClick = onNavigateToActivity
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    BarChartCanvas(
                        values = weeklyActiveValues,
                        labels = weeklyLabels,
                        barColor = MaterialTheme.colorScheme.primary,
                        targetLineValue = 45f
                    )
                }
            }

            // Challenges & Transformation Spotlight
            item {
                val spotlightChallenge = bundle.challenges.firstOrNull { it.isJoined } ?: bundle.challenges.firstOrNull()
                val unlockedCount = bundle.achievements.count { it.unlocked }
                val latestWeight = bundle.bodyMetrics.firstOrNull()?.weightKg ?: profile?.currentWeightKg ?: 0.0
                val targetWeight = profile?.targetWeightKg ?: latestWeight

                FitCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_transformation_spotlight"),
                    onClick = onNavigateToProgress
                ) {
                    SectionHeader(
                        title = "Challenges & Transformation",
                        subtitle = "$unlockedCount/${bundle.achievements.size} badges • ${bundle.personalRecords.size} PRs",
                        actionLabel = "Progress",
                        onActionClick = onNavigateToProgress
                    )
                    if (spotlightChallenge != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = AmberGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = spotlightChallenge.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${spotlightChallenge.currentValue}/${spotlightChallenge.targetValue} ${spotlightChallenge.unitLabel}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { spotlightChallenge.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (spotlightChallenge.isCompleted) EmeraldSuccess else MaterialTheme.colorScheme.primary
                        )
                    }
                    if (latestWeight > 0.0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.TrendingUp,
                                    contentDescription = null,
                                    tint = SkyCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Current: ${UnitConversions.formatWeight(latestWeight, isImperial)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "Goal: ${UnitConversions.formatWeight(targetWeight, isImperial)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = SkyCyan
                            )
                        }
                    }
                }
            }

            // Recent Workouts & Goal Progress
            item {
                SectionHeader(
                    title = "Recent Workouts",
                    subtitle = "${bundle.workouts.size} total logged sessions",
                    actionLabel = "All Workouts",
                    onActionClick = onNavigateToWorkout
                )
            }

            if (bundle.workouts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.FitnessCenter,
                        title = "No Workouts Logged Yet",
                        message = "Start a live workout timer or pick a beginner-to-pro program to see your history here.",
                        actionLabel = "Start First Workout",
                        onActionClick = onStartWorkoutClick
                    )
                }
            } else {
                items(bundle.workouts.take(3), key = { it.id }) { workout ->
                    FitCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onNavigateToWorkout
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                                        contentDescription = workout.categoryEnum.label,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = workout.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${workout.categoryEnum.label} • ${workout.dateKey}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${workout.durationSeconds / 60}m",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${workout.caloriesBurned} kcal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun RingLegendRow(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    AssistChip(
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        },
        shape = RoundedCornerShape(14.dp),
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    )
}

@Composable
private fun MacroPill(name: String, current: String, goal: String, color: Color) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall,
            color = color
        )
        Text(
            text = "$current / $goal",
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
