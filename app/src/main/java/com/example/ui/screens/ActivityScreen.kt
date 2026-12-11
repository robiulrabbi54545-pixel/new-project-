package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.core.StepSensorState
import com.example.core.UnitConversions
import com.example.core.WearableIntegrationHelper
import com.example.data.model.ActivityRecord
import com.example.ui.components.BarChartCanvas
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FitCard
import com.example.ui.components.FitSegmentedTabs
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.VioletSleep
import com.example.ui.viewmodel.FitTrackDataBundle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ActivityScreen(
    bundle: FitTrackDataBundle,
    sensorState: StepSensorState,
    onSensorPermissionGranted: () -> Unit,
    onLogManualActivity: (steps: Int, walkingKm: Double, runningKm: Double, activeMinutes: Int, caloriesBurned: Int) -> Unit,
    onDeleteActivity: (String) -> Unit,
    onAddWater: (Int) -> Unit,
    onDeleteWater: (String) -> Unit,
    onUpdateWaterGoal: (Int) -> Unit,
    onAddSleep: (bedtime: String, wakeTime: String, durationHours: Double, quality: Int, notes: String?) -> Unit,
    onDeleteSleep: (String) -> Unit,
    onUpdateSleepGoal: (Double) -> Unit
) {
    val context = LocalContext.current
    val wearableCapabilities = remember(context) { WearableIntegrationHelper.inspectCapabilities(context) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showActivityDialog by remember { mutableStateOf(false) }
    var showCustomWaterDialog by remember { mutableStateOf(false) }
    var showWaterGoalDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showSleepGoalDialog by remember { mutableStateOf(false) }

    val activityPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> if (granted) onSensorPermissionGranted() }
    )

    val profile = bundle.profile
    val isImperial = profile?.isImperial == true
    val stepGoal = (profile?.dailyStepGoal ?: 10000L).toInt()
    val waterGoal = (profile?.dailyWaterGoalMl ?: 2500L).toInt()
    val sleepGoal = profile?.dailySleepGoalHours ?: 8.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FitSegmentedTabs(
            tabs = listOf("Steps & Cardio", "Hydration", "Sleep"),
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
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Filled.Sensors,
                                        contentDescription = "Step sensor",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Activity & Step Sensor", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = when (sensorState) {
                                                is StepSensorState.Active -> "Hardware step counter active"
                                                StepSensorState.PermissionRequired -> "Grant Activity Recognition for live hardware steps"
                                                StepSensorState.HardwareUnavailable -> "No step counter sensor on device — manual logging active"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (sensorState is StepSensorState.PermissionRequired && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    TextButton(onClick = {
                                        activityPermLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                    }) {
                                        Text("Enable")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        FitCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Filled.Watch,
                                        contentDescription = "Wearable and Health Connect",
                                        tint = SkyCyan
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Smartwatch & Health Connect (${wearableCapabilities.healthConnectStatus.label})",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = if (wearableCapabilities.hasBleSupport) {
                                                "BLE watch pairing & Health Connect bridge available"
                                            } else {
                                                wearableCapabilities.healthConnectStatus.detail
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (!WearableIntegrationHelper.openHealthConnect(context)) {
                                            Toast.makeText(
                                                context,
                                                "Health Connect is unavailable on this device.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("activity_health_connect_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Watch, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Health Connect")
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (!WearableIntegrationHelper.openBluetoothSettings(context)) {
                                            Toast.makeText(
                                                context,
                                                "Bluetooth settings unavailable on this device.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("activity_bluetooth_watch_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Pair Watch")
                                }
                            }
                        }
                    }

                    item {
                        FitCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("TODAY'S STEPS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = "${bundle.todaySteps}",
                                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFamily)
                                    )
                                    Text(
                                        text = "Goal: $stepGoal steps",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { showActivityDialog = true },
                                    modifier = Modifier.testTag("log_activity_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Log Activity")
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { (bundle.todaySteps / stepGoal.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                ActivityStatColumn("Walk", UnitConversions.formatDistance(bundle.todayActivity?.walkingKm ?: 0.0, isImperial))
                                ActivityStatColumn("Run", UnitConversions.formatDistance(bundle.todayActivity?.runningKm ?: 0.0, isImperial))
                                ActivityStatColumn("Active", "${bundle.todayActiveMinutes} min")
                                ActivityStatColumn("Burned", "${bundle.todayCaloriesBurned} kcal")
                            }
                        }
                    }

                    item {
                        val keys = DateUtils.lastNDaysKeys(7)
                        val stepValues = keys.map { k ->
                            bundle.activityRecords.firstOrNull { it.dateKey == k }?.steps?.toFloat() ?: 0f
                        }
                        FitCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader(title = "7-Day Step Trend", subtitle = "Daily steps vs target")
                            Spacer(modifier = Modifier.height(10.dp))
                            BarChartCanvas(
                                values = stepValues,
                                labels = keys.map { DateUtils.dayInitialLabel(it) },
                                barColor = MaterialTheme.colorScheme.primary,
                                targetLineValue = stepGoal.toFloat()
                            )
                        }
                    }

                    item { SectionHeader(title = "Activity History", subtitle = "${bundle.activityRecords.size} days recorded") }
                    if (bundle.activityRecords.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.DirectionsWalk,
                                title = "No Activity Records Yet",
                                message = "Enable hardware step tracking or log your daily steps, walk, and run distance manually.",
                                actionLabel = "Log Today's Activity",
                                onActionClick = { showActivityDialog = true }
                            )
                        }
                    } else {
                        items(bundle.activityRecords, key = { it.id.ifBlank { it.dateKey } }) { rec ->
                            FitCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rec.dateKey, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${rec.sourceTypeEnum.label} • ${rec.activeMinutes} min • ${rec.caloriesBurned} kcal",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "${rec.steps} steps",
                                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = UnitConversions.formatDistance(rec.walkingKm + rec.runningKm, isImperial),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteActivity(rec.dateKey) }) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete activity record")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        FitCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("TODAY'S HYDRATION", style = MaterialTheme.typography.labelSmall, color = SkyCyan)
                                    Text(
                                        text = "${bundle.todayWaterMl} ml",
                                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = SkyCyan
                                    )
                                    Text(
                                        text = "Target: $waterGoal ml",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { showWaterGoalDialog = true }) {
                                    Text("Edit Goal")
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { (bundle.todayWaterMl / waterGoal.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp)),
                                color = SkyCyan
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(250, 500, 750).forEach { ml ->
                                    OutlinedButton(
                                        onClick = { onAddWater(ml) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("+${ml}ml")
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { showCustomWaterDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_water_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Add Custom Amount")
                            }
                        }
                    }

                    item {
                        val keys = DateUtils.lastNDaysKeys(7)
                        val waterValues = keys.map { k ->
                            bundle.waterLogs.filter { it.dateKey == k }.sumOf { it.amountMl }.toFloat()
                        }
                        FitCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader(title = "Weekly Hydration", subtitle = "Daily intake (mL)")
                            Spacer(modifier = Modifier.height(10.dp))
                            BarChartCanvas(
                                values = waterValues,
                                labels = keys.map { DateUtils.dayInitialLabel(it) },
                                barColor = SkyCyan,
                                targetLineValue = waterGoal.toFloat()
                            )
                        }
                    }

                    item { SectionHeader(title = "Hydration History", subtitle = "${bundle.waterLogs.size} entries") }
                    if (bundle.waterLogs.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.WaterDrop,
                                title = "No Hydration Logged",
                                message = "Tap +250ml or add a custom amount to start tracking hydration."
                            )
                        }
                    } else {
                        items(bundle.waterLogs.take(25), key = { it.id }) { log ->
                            FitCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${log.amountMl} ml",
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = SkyCyan
                                        )
                                        Text(log.dateKey, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteWater(log.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete water log")
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    item {
                        FitCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("SLEEP RECOVERY", style = MaterialTheme.typography.labelSmall, color = VioletSleep)
                                    val latest = bundle.sleepLogs.firstOrNull()
                                    Text(
                                        text = if (latest != null) "${latest.durationHours} hrs" else "No logs",
                                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = VioletSleep
                                    )
                                    Text(
                                        text = "Goal: ${sleepGoal}h • Manual & wearable-ready logging",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Button(
                                        onClick = { showSleepDialog = true },
                                        modifier = Modifier.testTag("log_sleep_button")
                                    ) {
                                        Text("Log Sleep")
                                    }
                                    TextButton(onClick = { showSleepGoalDialog = true }) {
                                        Text("Edit Goal")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        val keys = DateUtils.lastNDaysKeys(7)
                        val sleepValues = keys.map { k ->
                            bundle.sleepLogs.firstOrNull { it.dateKey == k }?.durationHours?.toFloat() ?: 0f
                        }
                        FitCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader(title = "Weekly Sleep Chart", subtitle = "Hours per night vs ${sleepGoal}h target")
                            Spacer(modifier = Modifier.height(10.dp))
                            BarChartCanvas(
                                values = sleepValues,
                                labels = keys.map { DateUtils.dayInitialLabel(it) },
                                barColor = VioletSleep,
                                targetLineValue = sleepGoal.toFloat()
                            )
                        }
                    }

                    item { SectionHeader(title = "Sleep History", subtitle = "${bundle.sleepLogs.size} nights logged") }
                    if (bundle.sleepLogs.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Bedtime,
                                title = "No Sleep Logs Yet",
                                message = "Log your bedtime and wake-up time to calculate recovery duration and quality trends.",
                                actionLabel = "Log Last Night",
                                onActionClick = { showSleepDialog = true }
                            )
                        }
                    } else {
                        items(bundle.sleepLogs, key = { it.id }) { log ->
                            FitCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${log.durationHours}h • ${log.bedtimeLabel} → ${log.wakeTimeLabel}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily)
                                        )
                                        Text(
                                            text = "${log.dateKey} • Quality ${log.qualityRating}/5 • ${log.sourceTypeEnum.label}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!log.notes.isNullOrBlank()) {
                                            Text(log.notes, style = MaterialTheme.typography.bodySmall, color = VioletSleep)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteSleep(log.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete sleep log")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showActivityDialog) {
        ManualActivityDialog(
            todayActivity = bundle.todayActivity,
            isImperial = isImperial,
            onDismiss = { showActivityDialog = false },
            onSave = { steps, walkKm, runKm, activeMins, cals ->
                onLogManualActivity(steps, walkKm, runKm, activeMins, cals)
                showActivityDialog = false
            }
        )
    }

    if (showCustomWaterDialog) {
        SingleNumberDialog(
            title = "Custom Water Amount",
            label = "Milliliters (ml)",
            initialValue = "350",
            onDismiss = { showCustomWaterDialog = false },
            onConfirm = { v ->
                val ml = v.toIntOrNull()?.coerceIn(1, 5000) ?: 250
                onAddWater(ml)
                showCustomWaterDialog = false
            }
        )
    }

    if (showWaterGoalDialog) {
        SingleNumberDialog(
            title = "Daily Water Target",
            label = "Target (ml)",
            initialValue = waterGoal.toString(),
            onDismiss = { showWaterGoalDialog = false },
            onConfirm = { v ->
                onUpdateWaterGoal(v.toIntOrNull()?.coerceIn(500, 10000) ?: 2500)
                showWaterGoalDialog = false
            }
        )
    }

    if (showSleepDialog) {
        LogSleepDialog(
            onDismiss = { showSleepDialog = false },
            onSave = { bed, wake, dur, quality, notes ->
                onAddSleep(bed, wake, dur, quality, notes)
                showSleepDialog = false
            }
        )
    }

    if (showSleepGoalDialog) {
        SingleNumberDialog(
            title = "Daily Sleep Target",
            label = "Target Hours",
            initialValue = sleepGoal.toString(),
            onDismiss = { showSleepGoalDialog = false },
            onConfirm = { v ->
                onUpdateSleepGoal(v.toDoubleOrNull()?.coerceIn(3.0, 14.0) ?: 8.0)
                showSleepGoalDialog = false
            }
        )
    }
}

@Composable
private fun ActivityStatColumn(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily))
    }
}

@Composable
private fun ManualActivityDialog(
    todayActivity: ActivityRecord?,
    isImperial: Boolean,
    onDismiss: () -> Unit,
    onSave: (steps: Int, walkKm: Double, runKm: Double, activeMins: Int, cals: Int) -> Unit
) {
    val initWalk = todayActivity?.walkingKm?.let { if (isImperial) UnitConversions.kmToMiles(it) else it } ?: 0.0
    val initRun = todayActivity?.runningKm?.let { if (isImperial) UnitConversions.kmToMiles(it) else it } ?: 0.0
    var stepsText by remember { mutableStateOf((todayActivity?.steps ?: 0L).coerceAtLeast(0L).toString()) }
    var walkText by remember { mutableStateOf(String.format(Locale.US, "%.2f", initWalk)) }
    var runText by remember { mutableStateOf(String.format(Locale.US, "%.2f", initRun)) }
    var minsText by remember { mutableStateOf((todayActivity?.activeMinutes ?: 0L).coerceAtLeast(0L).toString()) }
    var calsText by remember { mutableStateOf((todayActivity?.caloriesBurned ?: 0L).coerceAtLeast(0L).toString()) }
    val distUnit = if (isImperial) "mi" else "km"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Daily Activity") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = stepsText,
                    onValueChange = { stepsText = it.filter { c -> c.isDigit() } },
                    label = { Text("Steps") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = walkText,
                        onValueChange = { walkText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Walk ($distUnit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = runText,
                        onValueChange = { runText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Run ($distUnit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minsText,
                        onValueChange = { minsText = it.filter { c -> c.isDigit() } },
                        label = { Text("Active Min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = calsText,
                        onValueChange = { calsText = it.filter { c -> c.isDigit() } },
                        label = { Text("Calories") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val rawWalk = walkText.toDoubleOrNull() ?: 0.0
                val rawRun = runText.toDoubleOrNull() ?: 0.0
                val walkKm = if (isImperial) rawWalk / 0.621371 else rawWalk
                val runKm = if (isImperial) rawRun / 0.621371 else rawRun
                onSave(
                    stepsText.toIntOrNull() ?: 0,
                    walkKm,
                    runKm,
                    minsText.toIntOrNull() ?: 0,
                    calsText.toIntOrNull() ?: 0
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun LogSleepDialog(
    onDismiss: () -> Unit,
    onSave: (bedtime: String, wakeTime: String, durationHours: Double, quality: Int, notes: String?) -> Unit
) {
    var bedHour by remember { mutableStateOf("22") }
    var bedMin by remember { mutableStateOf("45") }
    var wakeHour by remember { mutableStateOf("06") }
    var wakeMin by remember { mutableStateOf("30") }
    var quality by remember { mutableIntStateOf(4) }
    var notes by remember { mutableStateOf("") }

    val duration = DateUtils.computeDurationHours(
        bedHour.toIntOrNull()?.coerceIn(0, 23) ?: 22,
        bedMin.toIntOrNull()?.coerceIn(0, 59) ?: 30,
        wakeHour.toIntOrNull()?.coerceIn(0, 23) ?: 6,
        wakeMin.toIntOrNull()?.coerceIn(0, 59) ?: 30
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Sleep Session") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Calculated Duration: ${duration}h",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = VioletSleep
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bedHour,
                        onValueChange = { bedHour = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Bed Hr (0-23)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = bedMin,
                        onValueChange = { bedMin = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Bed Min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wakeHour,
                        onValueChange = { wakeHour = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Wake Hr (0-23)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = wakeMin,
                        onValueChange = { wakeMin = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Wake Min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Sleep Quality: $quality / 5", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = quality.toFloat(),
                    onValueChange = { quality = it.roundToInt().coerceIn(1, 5) },
                    valueRange = 1f..5f,
                    steps = 3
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
                val bH = bedHour.toIntOrNull()?.coerceIn(0, 23) ?: 22
                val bM = bedMin.toIntOrNull()?.coerceIn(0, 59) ?: 30
                val wH = wakeHour.toIntOrNull()?.coerceIn(0, 23) ?: 6
                val wM = wakeMin.toIntOrNull()?.coerceIn(0, 59) ?: 30
                val bLabel = String.format(Locale.US, "%02d:%02d", bH, bM)
                val wLabel = String.format(Locale.US, "%02d:%02d", wH, wM)
                onSave(bLabel, wLabel, duration, quality, notes.ifBlank { null })
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SingleNumberDialog(
    title: String,
    label: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text(label) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true
            )
        },
        confirmButton = { Button(onClick = { onConfirm(text) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
