package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.core.UnitConversions
import com.example.ui.components.BarChartCanvas
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FitCard
import com.example.ui.components.FitSegmentedTabs
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrendLineChartCanvas
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.VioletSleep
import com.example.ui.viewmodel.FitTrackDataBundle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class AnalyticsMetric(val label: String) {
    STEPS("Steps"),
    CALORIES_BURNED("Burned kcal"),
    VOLUME("Volume kg"),
    NUTRITION("Intake kcal"),
    SLEEP("Sleep hrs"),
    WATER("Water ml")
}

private enum class TransformationTrendMetric(val label: String) {
    WEIGHT("Weight"),
    WAIST("Waist"),
    BODY_FAT("Body Fat %")
}

@Composable
fun ProgressScreen(
    bundle: FitTrackDataBundle,
    onLogBodyMetrics: (
        weightKg: Double,
        waistCm: Double?,
        chestCm: Double?,
        armsCm: Double?,
        bodyFatPercent: Double?,
        notes: String?
    ) -> Unit,
    onDeleteBodyMetric: (String) -> Unit,
    onToggleChallenge: (String) -> Unit,
    onUpdateGoals: (
        dailyStepGoal: Int,
        weeklyWorkoutGoal: Int,
        monthlyWorkoutGoal: Int,
        targetWeightKg: Double
    ) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showLogBodyDialog by remember { mutableStateOf(false) }
    var showEditGoalsDialog by remember { mutableStateOf(false) }
    var rangeDays by remember { mutableIntStateOf(7) }
    var bodyHorizonDays by remember { mutableIntStateOf(90) }
    var transformationMetric by remember { mutableStateOf(TransformationTrendMetric.WEIGHT) }
    var selectedMetric by remember { mutableStateOf(AnalyticsMetric.STEPS) }

    val profile = bundle.profile
    val isImperial = profile?.isImperial == true
    val currentWeight = bundle.bodyMetrics.firstOrNull()?.weightKg ?: profile?.currentWeightKg ?: 70.0
    val startingWeight = profile?.startingWeightKg ?: bundle.bodyMetrics.lastOrNull()?.weightKg ?: currentWeight
    val targetWeight = profile?.targetWeightKg ?: 68.0
    val heightCm = profile?.heightCm ?: 172.0
    val bmi = UnitConversions.calculateBmi(currentWeight, heightCm)
    val bmiCat = UnitConversions.bmiCategory(bmi)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FitSegmentedTabs(
            tabs = listOf("Transformation", "Analytics", "Gamification"),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier.widthIn(max = 760.dp)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        FitCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("CURRENT WEIGHT", style = MaterialTheme.typography.labelSmall, color = SkyCyan)
                                    Text(
                                        text = UnitConversions.formatWeight(currentWeight, isImperial),
                                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFamily)
                                    )
                                    Text(
                                        text = "BMI $bmi ($bmiCat) • Height ${if (isImperial) UnitConversions.cmToFeetInchesString(heightCm) else "${heightCm.roundToInt()} cm"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { showLogBodyDialog = true },
                                    modifier = Modifier.testTag("log_body_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Log")
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                WeightPoint("Start", UnitConversions.formatWeight(startingWeight, isImperial))
                                WeightPoint("Change", UnitConversions.formatWeight(currentWeight - startingWeight, isImperial))
                                WeightPoint("Target", UnitConversions.formatWeight(targetWeight, isImperial))
                            }
                        }
                    }

                    item {
                        val totalSpan = abs(targetWeight - startingWeight)
                        val goalFraction = if (totalSpan < 0.2) {
                            1f
                        } else {
                            val progressed = if (targetWeight < startingWeight) {
                                startingWeight - currentWeight
                            } else {
                                currentWeight - startingWeight
                            }
                            (progressed / totalSpan).toFloat().coerceIn(0f, 1f)
                        }
                        val remainingKg = abs(targetWeight - currentWeight)
                        val earliestWithGirth = bundle.bodyMetrics.lastOrNull()
                        val latestWaist = bundle.bodyMetrics.firstOrNull { it.waistCm != null }?.waistCm
                        val earliestWaist = bundle.bodyMetrics.lastOrNull { it.waistCm != null }?.waistCm
                        val latestBf = bundle.bodyMetrics.firstOrNull { it.bodyFatPercent != null }?.bodyFatPercent
                        val earliestBf = bundle.bodyMetrics.lastOrNull { it.bodyFatPercent != null }?.bodyFatPercent
                        val waistToHeight = if (latestWaist != null && heightCm > 0.0) {
                            String.format(Locale.US, "%.2f", latestWaist / heightCm)
                        } else null

                        FitCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "Transformation Milestones",
                                subtitle = "${bundle.bodyMetrics.size} check-ins • ${bundle.workouts.size} total workouts"
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = "Goal Progress: ${(goalFraction * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EmeraldSuccess
                                )
                                Text(
                                    text = "${UnitConversions.formatWeight(remainingKg, isImperial)} to target",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { goalFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = EmeraldSuccess
                            )
                            if ((latestWaist != null && earliestWaist != null && bundle.bodyMetrics.size > 1) ||
                                (latestBf != null && earliestBf != null && bundle.bodyMetrics.size > 1) ||
                                waistToHeight != null ||
                                earliestWithGirth != null
                            ) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    val waistDeltaLabel = if (latestWaist != null && earliestWaist != null) {
                                        val dCm = latestWaist - earliestWaist
                                        val sign = if (dCm > 0) "+" else ""
                                        if (isImperial) "$sign${UnitConversions.cmToInches(dCm)} in"
                                        else String.format(Locale.US, "%s%.1f cm", sign, dCm)
                                    } else "—"
                                    val bfDeltaLabel = if (latestBf != null && earliestBf != null) {
                                        val d = latestBf - earliestBf
                                        val sign = if (d > 0) "+" else ""
                                        String.format(Locale.US, "%s%.1f%%", sign, d)
                                    } else "—"
                                    WeightPoint("Waist Δ", waistDeltaLabel)
                                    WeightPoint("Body Fat Δ", bfDeltaLabel)
                                    WeightPoint("Waist/Height", waistToHeight ?: "—")
                                }
                            }
                        }
                    }

                    if (bundle.bodyMetrics.isNotEmpty()) {
                        item {
                            val horizonCutoff = if (bodyHorizonDays > 0) DateUtils.dateKeyDaysAgo(bodyHorizonDays) else ""
                            val scopedLogs = bundle.bodyMetrics
                                .filter { horizonCutoff.isEmpty() || it.dateKey >= horizonCutoff }
                                .reversed()
                            val chartLogs = scopedLogs.ifEmpty { bundle.bodyMetrics.reversed() }

                            val (series, lineColor) = when (transformationMetric) {
                                TransformationTrendMetric.WEIGHT -> {
                                    chartLogs.map {
                                        if (isImperial) UnitConversions.kgToLbs(it.weightKg).toFloat() else it.weightKg.toFloat()
                                    } to SkyCyan
                                }
                                TransformationTrendMetric.WAIST -> {
                                    val waistLogs = chartLogs.filter { it.waistCm != null }
                                    waistLogs.map {
                                        val cm = it.waistCm ?: 0.0
                                        if (isImperial) UnitConversions.cmToInches(cm).toFloat() else cm.toFloat()
                                    } to EmeraldSuccess
                                }
                                TransformationTrendMetric.BODY_FAT -> {
                                    val bfLogs = chartLogs.filter { it.bodyFatPercent != null }
                                    bfLogs.map { (it.bodyFatPercent ?: 0.0).toFloat() } to CoralFlame
                                }
                            }
                            val labels = when (transformationMetric) {
                                TransformationTrendMetric.WEIGHT -> chartLogs.map { it.dateKey.takeLast(5) }
                                TransformationTrendMetric.WAIST -> chartLogs.filter { it.waistCm != null }.map { it.dateKey.takeLast(5) }
                                TransformationTrendMetric.BODY_FAT -> chartLogs.filter { it.bodyFatPercent != null }.map { it.dateKey.takeLast(5) }
                            }

                            FitCard(modifier = Modifier.fillMaxWidth()) {
                                SectionHeader(
                                    title = "Long-Term Transformation",
                                    subtitle = "${series.size} logged points"
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(selected = bodyHorizonDays == 30, onClick = { bodyHorizonDays = 30 }, label = { Text("30D") })
                                    }
                                    item {
                                        FilterChip(selected = bodyHorizonDays == 90, onClick = { bodyHorizonDays = 90 }, label = { Text("90D") })
                                    }
                                    item {
                                        FilterChip(selected = bodyHorizonDays == 0, onClick = { bodyHorizonDays = 0 }, label = { Text("All Time") })
                                    }
                                    items(TransformationTrendMetric.entries) { m ->
                                        FilterChip(
                                            selected = transformationMetric == m,
                                            onClick = { transformationMetric = m },
                                            label = { Text(m.label) }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                if (series.isEmpty()) {
                                    Text(
                                        text = "Log ${transformationMetric.label.lowercase()} measurements to unlock this trend chart.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    TrendLineChartCanvas(
                                        values = series,
                                        labels = labels,
                                        lineColor = lineColor
                                    )
                                }
                            }
                        }
                    }

                    val latestMeasures = bundle.bodyMetrics.firstOrNull {
                        it.waistCm != null || it.chestCm != null || it.armsCm != null || it.bodyFatPercent != null
                    }
                    if (latestMeasures != null) {
                        item {
                            FitCard(modifier = Modifier.fillMaxWidth()) {
                                SectionHeader(title = "Latest Body Measurements", subtitle = latestMeasures.dateKey)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    fun fmtGirth(cm: Double?): String = cm?.let {
                                        if (isImperial) "${UnitConversions.cmToInches(it)} in" else "$it cm"
                                    } ?: "—"
                                    WeightPoint("Waist", fmtGirth(latestMeasures.waistCm))
                                    WeightPoint("Chest", fmtGirth(latestMeasures.chestCm))
                                    WeightPoint("Arms", fmtGirth(latestMeasures.armsCm))
                                    WeightPoint("Body Fat", latestMeasures.bodyFatPercent?.let { "${it}%" } ?: "—")
                                }
                            }
                        }
                    }

                    item { SectionHeader(title = "Measurement History", subtitle = "${bundle.bodyMetrics.size} entries") }
                    if (bundle.bodyMetrics.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.MonitorWeight,
                                title = "No Body Measurements Yet",
                                message = "Log your weight and optional waist, chest, or arm measurements to track trends.",
                                actionLabel = "Log First Weigh-In",
                                onActionClick = { showLogBodyDialog = true }
                            )
                        }
                    } else {
                        items(bundle.bodyMetrics, key = { it.id }) { log ->
                            FitCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = UnitConversions.formatWeight(log.weightKg, isImperial),
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily)
                                        )
                                        Text(
                                            text = buildString {
                                                append(log.dateKey)
                                                log.waistCm?.let {
                                                    val wStr = if (isImperial) "${UnitConversions.cmToInches(it)}in" else "${it}cm"
                                                    append(" • Waist $wStr")
                                                }
                                                log.bodyFatPercent?.let { append(" • BF ${it}%") }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteBodyMetric(log.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete measurement")
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = rangeDays == 7, onClick = { rangeDays = 7 }, label = { Text("7 Days") })
                            FilterChip(selected = rangeDays == 30, onClick = { rangeDays = 30 }, label = { Text("30 Days") })
                            FilterChip(selected = rangeDays == 90, onClick = { rangeDays = 90 }, label = { Text("90 Days") })
                        }
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AnalyticsMetric.entries) { m ->
                                FilterChip(selected = selectedMetric == m, onClick = { selectedMetric = m }, label = { Text(m.label) })
                            }
                        }
                    }

                    item {
                        val currentKeys = DateUtils.lastNDaysKeys(rangeDays)
                        val priorKeys = (rangeDays * 2 - 1 downTo rangeDays).map { DateUtils.dateKeyDaysAgo(it) }

                        fun seriesFor(keys: List<String>): List<Float> = keys.map { k ->
                            when (selectedMetric) {
                                AnalyticsMetric.STEPS -> bundle.activityRecords.firstOrNull { it.dateKey == k }?.steps?.toFloat() ?: 0f
                                AnalyticsMetric.CALORIES_BURNED -> {
                                    val a = bundle.activityRecords.firstOrNull { it.dateKey == k }?.caloriesBurned?.toFloat() ?: 0f
                                    val w = bundle.workouts.filter { it.dateKey == k }.sumOf { it.caloriesBurned }.toFloat()
                                    a + w
                                }
                                AnalyticsMetric.VOLUME -> bundle.workouts.filter { it.dateKey == k }.sumOf { it.totalVolumeKg }.toFloat()
                                AnalyticsMetric.NUTRITION -> bundle.nutritionLogs.filter { it.dateKey == k }.sumOf { it.calories }.toFloat()
                                AnalyticsMetric.SLEEP -> bundle.sleepLogs.firstOrNull { it.dateKey == k }?.durationHours?.toFloat() ?: 0f
                                AnalyticsMetric.WATER -> bundle.waterLogs.filter { it.dateKey == k }.sumOf { it.amountMl }.toFloat()
                            }
                        }

                        val currentVals = seriesFor(currentKeys)
                        val priorVals = seriesFor(priorKeys)
                        val currentAvg = if (currentVals.isNotEmpty()) currentVals.average() else 0.0
                        val priorAvg = if (priorVals.isNotEmpty()) priorVals.average() else 0.0
                        val deltaPct = if (priorAvg > 0.0) (((currentAvg - priorAvg) / priorAvg) * 100.0).roundToInt() else 0

                        val chartColor = when (selectedMetric) {
                            AnalyticsMetric.STEPS, AnalyticsMetric.VOLUME -> MaterialTheme.colorScheme.primary
                            AnalyticsMetric.CALORIES_BURNED, AnalyticsMetric.NUTRITION -> CoralFlame
                            AnalyticsMetric.SLEEP -> VioletSleep
                            AnalyticsMetric.WATER -> SkyCyan
                        }

                        FitCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "${selectedMetric.label} ($rangeDays-Day Trend)",
                                subtitle = "Avg: ${currentAvg.roundToInt()} • vs prior period: ${if (deltaPct >= 0) "+$deltaPct%" else "$deltaPct%"}"
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            if (rangeDays == 7) {
                                BarChartCanvas(
                                    values = currentVals,
                                    labels = currentKeys.map { DateUtils.dayInitialLabel(it) },
                                    barColor = chartColor
                                )
                            } else {
                                TrendLineChartCanvas(
                                    values = currentVals,
                                    labels = currentKeys.map { it.takeLast(5) },
                                    lineColor = chartColor
                                )
                            }
                        }
                    }

                    item {
                        val last7 = DateUtils.lastNDaysKeys(7).toSet()
                        val last30 = DateUtils.lastNDaysKeys(30).toSet()
                        val last90 = DateUtils.lastNDaysKeys(90).toSet()
                        val weeklyWorkouts = bundle.workouts.count { it.dateKey in last7 }
                        val monthlyWorkouts = bundle.workouts.count { it.dateKey in last30 }
                        val quarterWorkouts = bundle.workouts.count { it.dateKey in last90 }
                        val totalVolume90 = bundle.workouts.filter { it.dateKey in last90 }.sumOf { it.totalVolumeKg }
                        val totalDistance90 = bundle.workouts.filter { it.dateKey in last90 }.sumOf { it.distanceKm } +
                            bundle.activityRecords.filter { it.dateKey in last90 }.sumOf { it.walkingKm + it.runningKm }
                        val avgSleep = bundle.sleepLogs.take(7).map { it.durationHours }.let { if (it.isEmpty()) 0.0 else it.average() }

                        FitCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader(title = "Long-Term Performance Summary", subtitle = "Calculated from logged records")
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                WeightPoint("7d Workouts", "$weeklyWorkouts / ${profile?.weeklyWorkoutGoal ?: 4}")
                                WeightPoint("30d Workouts", "$monthlyWorkouts / ${profile?.monthlyWorkoutGoal ?: 16}")
                                WeightPoint("90d Workouts", "$quarterWorkouts")
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                WeightPoint("90d Volume", UnitConversions.formatWeight(totalVolume90, isImperial))
                                WeightPoint("90d Distance", UnitConversions.formatDistance(totalDistance90, isImperial))
                                WeightPoint("Avg Sleep (7d)", String.format(Locale.US, "%.1fh", avgSleep))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Active Streak: ${bundle.currentStreakDays} consecutive days",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                else -> {
                    item {
                        val unlockedCount = bundle.achievements.count { it.unlocked }
                        val completedChallenges = bundle.challenges.count { it.isCompleted }
                        FitCard(modifier = Modifier.fillMaxWidth(), highlightGlow = true) {
                            SectionHeader(
                                title = "Gamification Hub",
                                subtitle = "Streaks, challenges, achievements & personal records"
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                GamificationStatPill(
                                    icon = Icons.Filled.LocalFireDepartment,
                                    label = "Streak",
                                    value = "${bundle.currentStreakDays}d",
                                    color = CoralFlame
                                )
                                GamificationStatPill(
                                    icon = Icons.Filled.Flag,
                                    label = "Challenges",
                                    value = "$completedChallenges/${bundle.challenges.size}",
                                    color = SkyCyan
                                )
                                GamificationStatPill(
                                    icon = Icons.Filled.Verified,
                                    label = "Badges",
                                    value = "$unlockedCount/${bundle.achievements.size}",
                                    color = EmeraldSuccess
                                )
                                GamificationStatPill(
                                    icon = Icons.Filled.EmojiEvents,
                                    label = "PRs",
                                    value = "${bundle.personalRecords.size}",
                                    color = AmberGold
                                )
                            }
                        }
                    }

                    item {
                        FitCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "Personal Fitness Targets",
                                subtitle = "Tracked automatically across FitTrack",
                                actionLabel = "Edit",
                                onActionClick = { showEditGoalsDialog = true }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            val last7 = DateUtils.lastNDaysKeys(7).toSet()
                            val last30 = DateUtils.lastNDaysKeys(30).toSet()
                            val weeklyWorkouts = bundle.workouts.count { it.dateKey in last7 }
                            val monthlyWorkouts = bundle.workouts.count { it.dateKey in last30 }

                            GoalProgressRow("Daily Steps", bundle.todaySteps, (profile?.dailyStepGoal ?: 10000L).toInt())
                            Spacer(modifier = Modifier.height(8.dp))
                            GoalProgressRow("Weekly Workouts", weeklyWorkouts, (profile?.weeklyWorkoutGoal ?: 4L).toInt())
                            Spacer(modifier = Modifier.height(8.dp))
                            GoalProgressRow("Monthly Workouts", monthlyWorkouts, (profile?.monthlyWorkoutGoal ?: 16L).toInt())
                            Spacer(modifier = Modifier.height(8.dp))
                            GoalProgressRow("Daily Hydration (ml)", bundle.todayWaterMl, (profile?.dailyWaterGoalMl ?: 2500L).toInt())
                        }
                    }

                    item {
                        SectionHeader(
                            title = "Weekly & Monthly Challenges",
                            subtitle = "${bundle.challenges.count { it.isJoined }} active • ${bundle.challenges.count { it.isCompleted }} completed"
                        )
                    }

                    items(bundle.challenges, key = { it.id }) { challenge ->
                        FitCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = when {
                                challenge.isCompleted -> EmeraldSuccess
                                challenge.isJoined -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = SkyCyan.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = challenge.period.label.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SkyCyan,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (challenge.isCompleted) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = EmeraldSuccess.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = "COMPLETED",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = EmeraldSuccess,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(challenge.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        text = challenge.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                if (challenge.isJoined) {
                                    OutlinedButton(onClick = { onToggleChallenge(challenge.id) }) {
                                        Text("Joined")
                                    }
                                } else {
                                    Button(onClick = { onToggleChallenge(challenge.id) }) {
                                        Text("Join")
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = "${challenge.currentValue.coerceAtMost(challenge.targetValue)} / ${challenge.targetValue} ${challenge.unitLabel}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily)
                                )
                                Text(
                                    text = "${(challenge.progressFraction * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (challenge.isCompleted) EmeraldSuccess else MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { challenge.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = if (challenge.isCompleted) EmeraldSuccess else MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (bundle.personalRecords.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "Personal Records",
                                subtitle = "All-time best lifts from logged workouts"
                            )
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(bundle.personalRecords, key = { it.exerciseName }) { pr ->
                                    FitCard(modifier = Modifier.width(180.dp)) {
                                        Text("PR", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                                        Text(
                                            text = pr.exerciseName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = UnitConversions.formatWeight(pr.bestWeightKg, isImperial),
                                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = pr.dateKey,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        val unlocked = bundle.achievements.count { it.unlocked }
                        SectionHeader(
                            title = "Achievements",
                            subtitle = "$unlocked of ${bundle.achievements.size} unlocked from your real activity"
                        )
                    }

                    items(bundle.achievements, key = { it.id }) { ach ->
                        FitCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (ach.unlocked) EmeraldSuccess.copy(alpha = 0.18f)
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (ach.unlocked) Icons.Filled.Verified else Icons.Filled.EmojiEvents,
                                        contentDescription = ach.title,
                                        tint = if (ach.unlocked) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(ach.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            text = if (ach.unlocked) "UNLOCKED" else ach.progressText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (ach.unlocked) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(ach.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { ach.progressFraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = if (ach.unlocked) EmeraldSuccess else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogBodyDialog) {
        LogBodyDialog(
            isImperial = isImperial,
            initialWeightKg = currentWeight,
            onDismiss = { showLogBodyDialog = false },
            onSave = { wKg, waist, chest, arms, bf, notes ->
                onLogBodyMetrics(wKg, waist, chest, arms, bf, notes)
                showLogBodyDialog = false
            }
        )
    }

    if (showEditGoalsDialog) {
        EditGoalsDialog(
            stepGoal = (profile?.dailyStepGoal ?: 10000L).toInt(),
            weeklyGoal = (profile?.weeklyWorkoutGoal ?: 4L).toInt(),
            monthlyGoal = (profile?.monthlyWorkoutGoal ?: 16L).toInt(),
            targetWeightKg = targetWeight,
            isImperial = isImperial,
            onDismiss = { showEditGoalsDialog = false },
            onSave = { steps, wk, mo, twKg ->
                onUpdateGoals(steps, wk, mo, twKg)
                showEditGoalsDialog = false
            }
        )
    }
}

@Composable
private fun WeightPoint(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily))
    }
}

@Composable
private fun GamificationStatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = color, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun GoalProgressRow(label: String, current: Int, target: Int) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("$current / $target", style = MaterialTheme.typography.labelSmall)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (current / target.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}

@Composable
private fun LogBodyDialog(
    isImperial: Boolean,
    initialWeightKg: Double,
    onDismiss: () -> Unit,
    onSave: (Double, Double?, Double?, Double?, Double?, String?) -> Unit
) {
    val displayInit = if (isImperial) UnitConversions.kgToLbs(initialWeightKg) else initialWeightKg
    var weightText by remember { mutableStateOf(displayInit.toString()) }
    var waistText by remember { mutableStateOf("") }
    var chestText by remember { mutableStateOf("") }
    var armsText by remember { mutableStateOf("") }
    var bfText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Body Measurements") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text(if (isImperial) "Weight (lbs)" else "Weight (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                val girthUnit = if (isImperial) "in" else "cm"
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = waistText, onValueChange = { waistText = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Waist ($girthUnit)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = chestText, onValueChange = { chestText = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Chest ($girthUnit)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = armsText, onValueChange = { armsText = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Arms ($girthUnit)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = bfText, onValueChange = { bfText = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Body Fat %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                val rawW = weightText.toDoubleOrNull() ?: displayInit
                val wKg = if (isImperial) UnitConversions.lbsToKg(rawW) else rawW
                fun toCm(text: String): Double? = text.toDoubleOrNull()?.let { v ->
                    val cm = if (isImperial) v * 2.54 else v
                    ((cm * 10.0).roundToInt() / 10.0).coerceIn(10.0, 300.0)
                }
                onSave(
                    wKg.coerceIn(20.0, 400.0),
                    toCm(waistText),
                    toCm(chestText),
                    toCm(armsText),
                    bfText.toDoubleOrNull()?.coerceIn(2.0, 70.0),
                    notes.ifBlank { null }
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EditGoalsDialog(
    stepGoal: Int,
    weeklyGoal: Int,
    monthlyGoal: Int,
    targetWeightKg: Double,
    isImperial: Boolean,
    onDismiss: () -> Unit,
    onSave: (Int, Int, Int, Double) -> Unit
) {
    var steps by remember { mutableStateOf(stepGoal.toString()) }
    var wk by remember { mutableStateOf(weeklyGoal.toString()) }
    var mo by remember { mutableStateOf(monthlyGoal.toString()) }
    val initTw = if (isImperial) UnitConversions.kgToLbs(targetWeightKg) else targetWeightKg
    var tw by remember { mutableStateOf(initTw.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Fitness Goals") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = steps, onValueChange = { steps = it.filter { c -> c.isDigit() } }, label = { Text("Daily Steps Goal") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = wk, onValueChange = { wk = it.filter { c -> c.isDigit() } }, label = { Text("Weekly Workouts") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = mo, onValueChange = { mo = it.filter { c -> c.isDigit() } }, label = { Text("Monthly Workouts") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = tw, onValueChange = { tw = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text(if (isImperial) "Target Weight (lbs)" else "Target Weight (kg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            }
        },
        confirmButton = {
            Button(onClick = {
                val rawTw = tw.toDoubleOrNull() ?: initTw
                val twKg = if (isImperial) UnitConversions.lbsToKg(rawTw) else rawTw
                onSave(
                    (steps.toIntOrNull() ?: 10000).coerceIn(1000, 100000),
                    (wk.toIntOrNull() ?: 4).coerceIn(1, 14),
                    (mo.toIntOrNull() ?: 16).coerceIn(1, 60),
                    twKg.coerceIn(20.0, 400.0)
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
