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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FitTrackCatalog
import com.example.data.model.MealType
import com.example.data.model.NutritionSourceType
import com.example.data.model.ReferenceFoodItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FitCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StackedMacroBar
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SkyCyan
import com.example.ui.viewmodel.FitTrackDataBundle
import kotlin.math.roundToInt

@Composable
fun NutritionScreen(
    bundle: FitTrackDataBundle,
    onLogFood: (
        mealType: MealType,
        foodName: String,
        servingLabel: String,
        servings: Double,
        caloriesPerServing: Int,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        fiberG: Double,
        sourceType: NutritionSourceType
    ) -> Unit,
    onSaveCustomFood: (
        name: String,
        servingLabel: String,
        calories: Int,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        fiberG: Double
    ) -> Unit,
    onDeleteNutritionLog: (String) -> Unit,
    onUpdateNutritionGoals: (calories: Int, proteinG: Int, carbsG: Int, fatG: Int) -> Unit
) {
    var selectedMealType by remember { mutableStateOf(MealType.BREAKFAST) }
    var historyMealFilter by remember { mutableStateOf<MealType?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFoodForServing by remember { mutableStateOf<ReferenceFoodItem?>(null) }
    var showManualDialog by remember { mutableStateOf(false) }
    var showGoalsDialog by remember { mutableStateOf(false) }

    val profile = bundle.profile
    val calGoal = (profile?.dailyCalorieGoal ?: 2200L).toInt().coerceAtLeast(800)
    val protGoal = (profile?.dailyProteinGoalG ?: 140L).toInt().coerceAtLeast(20)
    val carbGoal = (profile?.dailyCarbsGoalG ?: 230L).toInt().coerceAtLeast(20)
    val fatGoal = (profile?.dailyFatGoalG ?: 70L).toInt().coerceAtLeast(10)

    val combinedFoods = remember(bundle.customFoods) {
        val customMapped = bundle.customFoods.map {
            ReferenceFoodItem(
                id = it.id,
                name = it.name,
                servingLabel = it.servingLabel,
                calories = it.calories.toInt(),
                proteinG = it.proteinG,
                carbsG = it.carbsG,
                fatG = it.fatG,
                fiberG = it.fiberG,
                sourceType = NutritionSourceType.MANUAL
            )
        }
        customMapped + FitTrackCatalog.referenceFoods
    }

    val filteredFoods = combinedFoods.filter {
        searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Daily Macros & Calorie Summary Card
            item {
                FitCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("DAILY NUTRITION", style = MaterialTheme.typography.labelSmall, color = CoralFlame)
                            Text(
                                text = "${bundle.todayCaloriesConsumed} / $calGoal kcal",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily)
                            )
                        }
                        TextButton(onClick = { showGoalsDialog = true }) {
                            Text("Edit Goals")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { (bundle.todayCaloriesConsumed / calGoal.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = CoralFlame
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    StackedMacroBar(
                        proteinG = bundle.todayProteinG,
                        carbsG = bundle.todayCarbsG,
                        fatG = bundle.todayFatG
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    MacroProgressRow("Protein", bundle.todayProteinG, protGoal.toDouble(), MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    MacroProgressRow("Carbs", bundle.todayCarbsG, carbGoal.toDouble(), SkyCyan)
                    Spacer(modifier = Modifier.height(8.dp))
                    MacroProgressRow("Fats", bundle.todayFatG, fatGoal.toDouble(), CoralFlame)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Fiber today: ${bundle.todayFiberG.roundToInt()}g",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Meal Category Selector + Manual Entry
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Log to Meal", style = MaterialTheme.typography.titleMedium)
                    Button(
                        onClick = { showManualDialog = true },
                        modifier = Modifier.testTag("manual_food_entry_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Manual / Custom")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MealType.entries) { meal ->
                        FilterChip(
                            selected = selectedMealType == meal,
                            onClick = { selectedMealType = meal },
                            label = { Text(meal.label) }
                        )
                    }
                }
            }

            // Food Search
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search foods & custom meals") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            items(filteredFoods, key = { it.id }) { food ->
                FitCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { selectedFoodForServing = food }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(food.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(modifier = Modifier.width(8.dp))
                                SourceBadge(food.sourceType)
                            }
                            Text(
                                text = "${food.servingLabel} • P ${food.proteinG.roundToInt()}g • C ${food.carbsG.roundToInt()}g • F ${food.fatG.roundToInt()}g",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${food.calories} kcal",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = CoralFlame
                        )
                    }
                }
            }

            // Today's Meal History
            item {
                SectionHeader(
                    title = "Today's Meals",
                    subtitle = "${bundle.todayNutrition.size} items logged today"
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = historyMealFilter == null,
                            onClick = { historyMealFilter = null },
                            label = { Text("All") }
                        )
                    }
                    items(MealType.entries) { m ->
                        FilterChip(
                            selected = historyMealFilter == m,
                            onClick = { historyMealFilter = if (historyMealFilter == m) null else m },
                            label = { Text(m.label) }
                        )
                    }
                }
            }

            val todayMeals = if (historyMealFilter == null) {
                bundle.todayNutrition
            } else {
                bundle.todayNutrition.filter { it.mealTypeEnum == historyMealFilter }
            }
            if (todayMeals.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Restaurant,
                        title = "No Meals Logged Today",
                        message = "Tap any food above or enter a custom meal to track calories and macros.",
                        actionLabel = "Add Custom Food",
                        onActionClick = { showManualDialog = true }
                    )
                }
            } else {
                items(todayMeals, key = { it.id }) { log ->
                    FitCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(log.foodName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    SourceBadge(log.sourceTypeEnum)
                                }
                                Text(
                                    text = "${log.mealTypeEnum.label} • ${log.servings}x (${log.servingLabel})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "P ${log.proteinG.roundToInt()}g • C ${log.carbsG.roundToInt()}g • F ${log.fatG.roundToInt()}g • Fiber ${log.fiberG.roundToInt()}g",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SkyCyan
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${log.calories} kcal",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = CoralFlame
                                )
                                IconButton(onClick = { onDeleteNutritionLog(log.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete meal")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedFoodForServing?.let { food ->
        var servings by remember { mutableDoubleStateOf(1.0) }
        var mealType by remember { mutableStateOf(selectedMealType) }
        AlertDialog(
            onDismissRequest = { selectedFoodForServing = null },
            title = { Text("Add ${food.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${food.servingLabel} • Source: ${food.sourceType.label}", style = MaterialTheme.typography.bodySmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MealType.entries) { m ->
                            FilterChip(selected = mealType == m, onClick = { mealType = m }, label = { Text(m.label) })
                        }
                    }
                    Text("Servings:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.5, 1.0, 1.5, 2.0).forEach { mult ->
                            FilterChip(selected = servings == mult, onClick = { servings = mult }, label = { Text("${mult}x") })
                        }
                    }
                    Text(
                        text = "Total: ${(food.calories * servings).roundToInt()} kcal • P ${(food.proteinG * servings).roundToInt()}g",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = CoralFlame
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onLogFood(mealType, food.name, food.servingLabel, servings, food.calories, food.proteinG, food.carbsG, food.fatG, food.fiberG, food.sourceType)
                    selectedFoodForServing = null
                }) { Text("Log Food") }
            },
            dismissButton = { TextButton(onClick = { selectedFoodForServing = null }) { Text("Cancel") } }
        )
    }

    if (showManualDialog) {
        ManualFoodDialog(
            initialMeal = selectedMealType,
            onDismiss = { showManualDialog = false },
            onSave = { meal, name, serving, cals, p, c, f, fiber, savePreset ->
                onLogFood(meal, name, serving, 1.0, cals, p, c, f, fiber, NutritionSourceType.MANUAL)
                if (savePreset) {
                    onSaveCustomFood(name, serving, cals, p, c, f, fiber)
                }
                showManualDialog = false
            }
        )
    }

    if (showGoalsDialog) {
        EditNutritionGoalsDialog(
            calGoal = calGoal,
            protGoal = protGoal,
            carbGoal = carbGoal,
            fatGoal = fatGoal,
            onDismiss = { showGoalsDialog = false },
            onSave = { cal, p, c, f ->
                onUpdateNutritionGoals(cal, p, c, f)
                showGoalsDialog = false
            }
        )
    }
}

@Composable
private fun MacroProgressRow(name: String, current: Double, goal: Double, color: Color) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, style = MaterialTheme.typography.bodySmall, color = color)
            Text(
                text = "${current.roundToInt()}g / ${goal.roundToInt()}g",
                style = MaterialTheme.typography.labelSmall
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (current / goal.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color
        )
    }
}

@Composable
private fun SourceBadge(source: NutritionSourceType) {
    val color = when (source) {
        NutritionSourceType.DATABASE -> EmeraldSuccess
        NutritionSourceType.ESTIMATE -> AmberGold
        NutritionSourceType.MANUAL -> SkyCyan
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f)
    ) {
        Text(
            text = source.label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun ManualFoodDialog(
    initialMeal: MealType,
    onDismiss: () -> Unit,
    onSave: (MealType, String, String, Int, Double, Double, Double, Double, Boolean) -> Unit
) {
    var meal by remember { mutableStateOf(initialMeal) }
    var name by remember { mutableStateOf("") }
    var serving by remember { mutableStateOf("1 serving") }
    var cals by remember { mutableStateOf("350") }
    var protein by remember { mutableStateOf("25") }
    var carbs by remember { mutableStateOf("35") }
    var fat by remember { mutableStateOf("10") }
    var fiber by remember { mutableStateOf("4") }
    var savePreset by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manual Food Entry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MealType.entries) { m ->
                        FilterChip(selected = meal == m, onClick = { meal = m }, label = { Text(m.label) })
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Food / Meal Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = serving, onValueChange = { serving = it }, label = { Text("Serving") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = cals, onValueChange = { cals = it.filter { c -> c.isDigit() } }, label = { Text("Calories") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = protein, onValueChange = { protein = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Protein (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = carbs, onValueChange = { carbs = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Carbs (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fat, onValueChange = { fat = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Fat (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = fiber, onValueChange = { fiber = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Fiber (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = savePreset, onCheckedChange = { savePreset = it })
                    Text("Save to My Custom Foods", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) {
                    onSave(
                        meal,
                        name.trim(),
                        serving.ifBlank { "1 serving" },
                        cals.toIntOrNull() ?: 0,
                        protein.toDoubleOrNull() ?: 0.0,
                        carbs.toDoubleOrNull() ?: 0.0,
                        fat.toDoubleOrNull() ?: 0.0,
                        fiber.toDoubleOrNull() ?: 0.0,
                        savePreset
                    )
                }
            }) { Text("Save & Log") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EditNutritionGoalsDialog(
    calGoal: Int,
    protGoal: Int,
    carbGoal: Int,
    fatGoal: Int,
    onDismiss: () -> Unit,
    onSave: (Int, Int, Int, Int) -> Unit
) {
    var cal by remember { mutableStateOf(calGoal.toString()) }
    var prot by remember { mutableStateOf(protGoal.toString()) }
    var carb by remember { mutableStateOf(carbGoal.toString()) }
    var fat by remember { mutableStateOf(fatGoal.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customize Nutrition Goals") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = cal, onValueChange = { cal = it.filter { c -> c.isDigit() } }, label = { Text("Daily Calories (kcal)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = prot, onValueChange = { prot = it.filter { c -> c.isDigit() } }, label = { Text("Protein (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = carb, onValueChange = { carb = it.filter { c -> c.isDigit() } }, label = { Text("Carbs (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = fat, onValueChange = { fat = it.filter { c -> c.isDigit() } }, label = { Text("Fats (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    (cal.toIntOrNull() ?: 2200).coerceIn(800, 10000),
                    (prot.toIntOrNull() ?: 140).coerceIn(20, 500),
                    (carb.toIntOrNull() ?: 230).coerceIn(20, 1000),
                    (fat.toIntOrNull() ?: 70).coerceIn(10, 300)
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
