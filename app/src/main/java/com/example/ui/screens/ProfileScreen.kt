package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.StepSensorState
import com.example.core.ThemeMode
import com.example.core.WearableIntegrationHelper
import com.example.data.model.ActivityLevel
import com.example.data.model.FitnessGoal
import com.example.data.model.FitnessLevel
import com.example.data.model.UnitSystem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FitCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.WearableIntegrationCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.FitTrackDataBundle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    bundle: FitTrackDataBundle,
    themeMode: ThemeMode,
    sensorState: StepSensorState,
    healthConnectPreferred: Boolean,
    exportedJson: String?,
    onThemeModeChange: (ThemeMode) -> Unit,
    onToggleHealthConnectPreferred: (Boolean) -> Unit,
    onUpdateProfile: (Map<String, Any?>) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onDeleteNotification: (String) -> Unit,
    onTriggerReminderCheck: () -> Unit,
    onExportData: () -> Unit,
    onDismissExport: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val profile = bundle.profile
    val context = LocalContext.current
    val wearableCapabilities = remember(context) { WearableIntegrationHelper.inspectCapabilities(context) }
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) {
                    // Photo Picker transient grants still work for the current session
                }
                onUpdateProfile(mapOf("photoUrl" to uri.toString().take(500)))
            }
        }
    )

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { _ -> }
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                FitCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                .clickable {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (!profile?.photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = profile?.photoUrl,
                                    contentDescription = "Profile photo",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = "Select avatar",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName ?: "Athlete",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            if (!profile?.email.isNullOrBlank()) {
                                Text(
                                    text = profile?.email.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${profile?.fitnessLevelEnum?.label ?: "Beginner"} • ${profile?.fitnessGoalEnum?.label ?: "Stay Healthy"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        TextButton(onClick = { showEditProfileDialog = true }) {
                            Text("Edit")
                        }
                    }
                }
            }

            // Appearance & Units
            item {
                FitCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(title = "Appearance & Units", subtitle = "Synced preferences")
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Theme", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Measurement System", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UnitSystem.entries.forEach { unit ->
                            FilterChip(
                                selected = profile?.unitSystemEnum == unit,
                                onClick = { onUpdateProfile(mapOf("unitSystem" to unit.name)) },
                                label = { Text(unit.label) }
                            )
                        }
                    }
                }
            }

            // Wearables & Health Connect
            item {
                WearableIntegrationCard(
                    capabilities = wearableCapabilities,
                    sensorState = sensorState,
                    healthConnectPreferred = healthConnectPreferred,
                    onToggleHealthConnectPreferred = onToggleHealthConnectPreferred,
                    onOpenHealthConnect = {
                        if (!WearableIntegrationHelper.openHealthConnect(context)) {
                            Toast.makeText(
                                context,
                                "Health Connect is not available on this device.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onOpenBluetoothSettings = {
                        if (!WearableIntegrationHelper.openBluetoothSettings(context)) {
                            Toast.makeText(
                                context,
                                "Bluetooth settings unavailable on this device.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }

            // Notification Preferences
            item {
                FitCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(
                        title = "Reminders & Notifications",
                        actionLabel = "Check Now",
                        onActionClick = onTriggerReminderCheck
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ReminderToggleRow(
                        label = "Workout Reminders",
                        checked = profile?.workoutRemindersEnabled ?: true,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onUpdateProfile(mapOf("workoutRemindersEnabled" to enabled))
                        }
                    )
                    ReminderToggleRow(
                        label = "Hydration Reminders",
                        checked = profile?.hydrationRemindersEnabled ?: true,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onUpdateProfile(mapOf("hydrationRemindersEnabled" to enabled))
                        }
                    )
                    ReminderToggleRow(
                        label = "Goal & Achievement Alerts",
                        checked = profile?.goalRemindersEnabled ?: true,
                        onCheckedChange = { enabled ->
                            onUpdateProfile(mapOf("goalRemindersEnabled" to enabled))
                        }
                    )
                }
            }

            // Notification Center
            item {
                SectionHeader(
                    title = "Notification Center",
                    subtitle = "${bundle.notifications.count { !it.readFlag }} unread"
                )
            }
            if (bundle.notifications.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.NotificationsActive,
                        title = "You're All Caught Up",
                        message = "Workout completions, hydration reminders, and unlocked achievements appear here."
                    )
                }
            } else {
                items(bundle.notifications.take(12), key = { it.id }) { notif ->
                    FitCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { if (!notif.readFlag) onMarkNotificationRead(notif.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!notif.readFlag) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(notif.title, style = MaterialTheme.typography.titleSmall)
                                }
                                Text(notif.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteNotification(notif.id) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete notification")
                            }
                        }
                    }
                }
            }

            // Account & Data Management
            item {
                FitCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(title = "Account & Cloud Data", subtitle = "Firestore Sync Active")
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onExportData,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_data_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export All FitTrack Data (JSON)")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delete Cloud Data & Sign Out")
                    }
                }
            }
        }
    }

    if (showEditProfileDialog) {
        var nameInput by remember { mutableStateOf(profile?.displayName ?: "Athlete") }
        var ageInput by remember { mutableStateOf((profile?.age ?: 28L).toString()) }
        var heightInput by remember { mutableStateOf((profile?.heightCm ?: 172.0).toInt().toString()) }
        var levelInput by remember { mutableStateOf(profile?.fitnessLevelEnum ?: FitnessLevel.BEGINNER) }
        var activityInput by remember { mutableStateOf(profile?.activityLevelEnum ?: ActivityLevel.MODERATE) }
        var goalInput by remember { mutableStateOf(profile?.fitnessGoalEnum ?: FitnessGoal.STAY_HEALTHY) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edit Fitness Profile") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ageInput,
                            onValueChange = { ageInput = it.filter { c -> c.isDigit() } },
                            label = { Text("Age") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = heightInput,
                            onValueChange = { heightInput = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Height (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text("Fitness Level", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FitnessLevel.entries.forEach { lvl ->
                            FilterChip(selected = levelInput == lvl, onClick = { levelInput = lvl }, label = { Text(lvl.label) })
                        }
                    }
                    Text("Activity Level", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ActivityLevel.entries.forEach { act ->
                            FilterChip(selected = activityInput == act, onClick = { activityInput = act }, label = { Text(act.label) })
                        }
                    }
                    Text("Primary Goal", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FitnessGoal.entries.forEach { g ->
                            FilterChip(selected = goalInput == g, onClick = { goalInput = g }, label = { Text(g.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val updates = mutableMapOf<String, Any?>(
                        "fitnessLevel" to levelInput.name,
                        "activityLevel" to activityInput.name,
                        "fitnessGoal" to goalInput.name,
                        "age" to (ageInput.toLongOrNull() ?: 28L).coerceIn(13L, 100L),
                        "heightCm" to (heightInput.toDoubleOrNull() ?: 172.0).coerceIn(100.0, 240.0)
                    )
                    if (nameInput.isNotBlank()) {
                        updates["displayName"] = nameInput.trim().take(80)
                    }
                    onUpdateProfile(updates)
                    showEditProfileDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditProfileDialog = false }) { Text("Cancel") } }
        )
    }

    if (exportedJson != null) {
        AlertDialog(
            onDismissRequest = onDismissExport,
            title = { Text("Exported FitTrack JSON") },
            text = {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) {
                    Text(
                        text = exportedJson,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier
                            .padding(10.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        clipboardManager.setText(AnnotatedString(exportedJson))
                        Toast.makeText(context, "Copied JSON to clipboard", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy")
                    }
                    TextButton(onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "FitTrack Data Export")
                            putExtra(Intent.EXTRA_TEXT, exportedJson)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Export FitTrack Data"))
                    }) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share")
                    }
                    Button(onClick = onDismissExport) { Text("Close") }
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete All FitTrack Data?") },
            text = { Text("This permanently deletes your cloud workouts, nutrition logs, sleep, body metrics, and profile from Firestore.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Forever") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ReminderToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
