package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

inline fun <reified T : Enum<T>> safeEnum(raw: String?, default: T): T {
    if (raw.isNullOrBlank()) return default
    return enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default
}

enum class FitnessLevel(val label: String, val subtitle: String) {
    BEGINNER("Beginner", "Just getting started or returning after a break"),
    INTERMEDIATE("Intermediate", "Consistent 3–4x weekly training"),
    ADVANCED("Advanced", "Structured splits and progressive overload"),
    PROFESSIONAL("Professional", "High-volume athletic performance")
}

enum class ActivityLevel(val label: String, val multiplier: Double) {
    SEDENTARY("Sedentary", 1.2),
    LIGHT("Lightly Active", 1.375),
    MODERATE("Moderately Active", 1.55),
    ACTIVE("Very Active", 1.725),
    ATHLETE("Athlete", 1.9)
}

enum class FitnessGoal(val label: String) {
    LOSE_WEIGHT("Lose Fat"),
    BUILD_MUSCLE("Build Muscle"),
    IMPROVE_ENDURANCE("Boost Endurance"),
    STAY_HEALTHY("Stay Healthy"),
    ATHLETIC_PERFORMANCE("Peak Performance")
}

enum class UnitSystem(val label: String) {
    METRIC("Metric (kg, cm, km)"),
    IMPERIAL("Imperial (lbs, ft, mi)")
}

enum class WorkoutCategory(val label: String) {
    STRENGTH("Strength"),
    BODYBUILDING("Bodybuilding"),
    CARDIO("Cardio"),
    RUNNING("Running"),
    WALKING("Walking"),
    CYCLING("Cycling"),
    SWIMMING("Swimming"),
    YOGA("Yoga"),
    HIIT("HIIT"),
    HOME("Home Workout"),
    MOBILITY("Mobility")
}

enum class MealType(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACKS("Snacks")
}

enum class NutritionSourceType(val label: String) {
    DATABASE("Verified DB"),
    ESTIMATE("Estimate"),
    MANUAL("Manual")
}

enum class SleepSourceType(val label: String) {
    MANUAL("Manual Log"),
    HEALTH_CONNECT("Health Connect")
}

enum class ActivitySourceType(val label: String) {
    DEVICE_SENSOR("Device Sensor"),
    MANUAL("Manual Log")
}

enum class NotificationCategory(val label: String) {
    WORKOUT("Workout"),
    HYDRATION("Hydration"),
    GOAL("Goal"),
    ACHIEVEMENT("Achievement")
}

enum class CoachMode(val label: String, val tagline: String) {
    BEGINNER("Beginner Coach", "Form fundamentals & confidence building"),
    STRENGTH("Strength Coach", "Progressive overload & compound lifts"),
    WEIGHT_MANAGEMENT("Weight Coach", "Sustainable calorie & habit strategy"),
    NUTRITION("Nutrition Assistant", "Macros, meal balance & fueling"),
    ADVANCED("Advanced Coach", "Periodization, peaking & recovery")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Athlete",
    val email: String? = null,
    val photoUrl: String? = null,
    val age: Long = 28L,
    val heightCm: Double = 172.0,
    val currentWeightKg: Double = 70.0,
    val startingWeightKg: Double = 70.0,
    val targetWeightKg: Double = 68.0,
    val fitnessLevel: String = FitnessLevel.BEGINNER.name,
    val activityLevel: String = ActivityLevel.MODERATE.name,
    val fitnessGoal: String = FitnessGoal.STAY_HEALTHY.name,
    val preferredWorkoutType: String = "Strength",
    val availableEquipment: String = "Dumbbells, Bodyweight",
    val workoutDaysPerWeek: Long = 3L,
    val dailyStepGoal: Long = 10000L,
    val dailyCalorieGoal: Long = 2200L,
    val dailyBurnGoal: Long = 500L,
    val dailyWaterGoalMl: Long = 2500L,
    val dailySleepGoalHours: Double = 8.0,
    val dailyProteinGoalG: Long = 140L,
    val dailyCarbsGoalG: Long = 230L,
    val dailyFatGoalG: Long = 70L,
    val weeklyWorkoutGoal: Long = 4L,
    val monthlyWorkoutGoal: Long = 16L,
    val unitSystem: String = UnitSystem.METRIC.name,
    val workoutRemindersEnabled: Boolean = true,
    val hydrationRemindersEnabled: Boolean = true,
    val goalRemindersEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val fitnessLevelEnum: FitnessLevel get() = safeEnum(fitnessLevel, FitnessLevel.BEGINNER)
    val activityLevelEnum: ActivityLevel get() = safeEnum(activityLevel, ActivityLevel.MODERATE)
    val fitnessGoalEnum: FitnessGoal get() = safeEnum(fitnessGoal, FitnessGoal.STAY_HEALTHY)
    val unitSystemEnum: UnitSystem get() = safeEnum(unitSystem, UnitSystem.METRIC)
    val isImperial: Boolean get() = unitSystemEnum == UnitSystem.IMPERIAL
}

@Keep
@IgnoreExtraProperties
data class ExerciseEntry(
    val name: String = "",
    val muscleGroup: String = "",
    val sets: Long = 3L,
    val reps: Long = 10L,
    val weightKg: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class WorkoutLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = WorkoutCategory.STRENGTH.name,
    val dateKey: String = "",
    val durationSeconds: Long = 0L,
    val caloriesBurned: Long = 0L,
    val totalVolumeKg: Double = 0.0,
    val distanceKm: Double = 0.0,
    val exerciseCount: Long = 0L,
    val totalSets: Long = 0L,
    val exercises: List<ExerciseEntry> = emptyList(),
    val notes: String? = null,
    val savedAsTemplate: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: WorkoutCategory get() = safeEnum(category, WorkoutCategory.STRENGTH)
}

@Keep
@IgnoreExtraProperties
data class WorkoutTemplate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = WorkoutCategory.STRENGTH.name,
    val difficulty: String = "BEGINNER",
    val estimatedMinutes: Long = 30L,
    val exercises: List<ExerciseEntry> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val categoryEnum: WorkoutCategory get() = safeEnum(category, WorkoutCategory.STRENGTH)
}

@Keep
@IgnoreExtraProperties
data class NutritionLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val mealType: String = MealType.BREAKFAST.name,
    val foodName: String = "",
    val servingLabel: String = "1 serving",
    val servings: Double = 1.0,
    val calories: Long = 0L,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val sourceType: String = NutritionSourceType.DATABASE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val mealTypeEnum: MealType get() = safeEnum(mealType, MealType.BREAKFAST)
    val sourceTypeEnum: NutritionSourceType get() = safeEnum(sourceType, NutritionSourceType.DATABASE)
}

@Keep
@IgnoreExtraProperties
data class CustomFood(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val servingLabel: String = "1 serving",
    val calories: Long = 0L,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WaterLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val amountMl: Long = 250L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SleepLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val bedtimeLabel: String = "22:30",
    val wakeTimeLabel: String = "06:30",
    val durationHours: Double = 8.0,
    val qualityRating: Long = 4L,
    val sourceType: String = SleepSourceType.MANUAL.name,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val sourceTypeEnum: SleepSourceType get() = safeEnum(sourceType, SleepSourceType.MANUAL)
}

@Keep
@IgnoreExtraProperties
data class BodyMetricLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val weightKg: Double = 70.0,
    val waistCm: Double? = null,
    val chestCm: Double? = null,
    val armsCm: Double? = null,
    val bodyFatPercent: Double? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val steps: Long = 0L,
    val walkingKm: Double = 0.0,
    val runningKm: Double = 0.0,
    val activeMinutes: Long = 0L,
    val caloriesBurned: Long = 0L,
    val sourceType: String = ActivitySourceType.MANUAL.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val sourceTypeEnum: ActivitySourceType get() = safeEnum(sourceType, ActivitySourceType.MANUAL)
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = NotificationCategory.GOAL.name,
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: NotificationCategory get() = safeEnum(category, NotificationCategory.GOAL)
}

data class AchievementStatus(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val progressText: String,
    val progressFraction: Float
)

data class PersonalRecord(
    val exerciseName: String,
    val bestWeightKg: Double,
    val bestVolumeKg: Double,
    val dateKey: String
)

data class CoachChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String,
    val mode: CoachMode
)

data class GeneratedWorkoutPlan(
    val planTitle: String,
    val targetLevel: String,
    val focusSummary: String,
    val exercises: List<ExerciseEntry>,
    val safetyNote: String
)

data class ProgressSuggestionItem(
    val area: String,
    val headline: String,
    val actionStep: String,
    val rationale: String
)

data class GeneratedProgressAdvice(
    val readinessTitle: String,
    val fitnessLevelAdaptedNote: String,
    val suggestions: List<ProgressSuggestionItem>,
    val nextWeekTarget: String
)

enum class ChallengePeriod(val label: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

data class FitnessChallenge(
    val id: String,
    val title: String,
    val description: String,
    val period: ChallengePeriod,
    val targetValue: Int,
    val currentValue: Int,
    val unitLabel: String,
    val isJoined: Boolean
) {
    val isCompleted: Boolean get() = currentValue >= targetValue
    val progressFraction: Float get() = (currentValue / targetValue.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
}
