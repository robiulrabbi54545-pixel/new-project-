package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DateUtils
import com.example.core.NotificationHelper
import com.example.core.PreferencesManager
import com.example.core.StepSensorManager
import com.example.core.StepSensorState
import com.example.core.ThemeMode
import com.example.core.UnitConversions
import com.example.data.model.AchievementStatus
import com.example.data.model.ActivityRecord
import com.example.data.model.ActivitySourceType
import com.example.data.model.ActivityLevel
import com.example.data.model.AppNotification
import com.example.data.model.BodyMetricLog
import com.example.data.model.ChallengePeriod
import com.example.data.model.CoachChatMessage
import com.example.data.model.CoachMode
import com.example.data.model.CustomFood
import com.example.data.model.ExerciseEntry
import com.example.data.model.FitnessChallenge
import com.example.data.model.FitnessGoal
import com.example.data.model.FitnessLevel
import com.example.data.model.GeneratedProgressAdvice
import com.example.data.model.GeneratedWorkoutPlan
import com.example.data.model.MealType
import com.example.data.model.NotificationCategory
import com.example.data.model.NutritionLog
import com.example.data.model.NutritionSourceType
import com.example.data.model.PersonalRecord
import com.example.data.model.SleepLog
import com.example.data.model.SleepSourceType
import com.example.data.model.UnitSystem
import com.example.data.model.UserProfile
import com.example.data.model.WaterLog
import com.example.data.model.WorkoutCategory
import com.example.data.model.WorkoutLog
import com.example.data.model.WorkoutTemplate
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.FitTrackRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

private const val TAG = "FitTrackVM"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiChatUiState {
    data object Idle : AiChatUiState
    data object Loading : AiChatUiState
    data class Streaming(val partialText: String) : AiChatUiState
    data class Ready(val lastReply: String) : AiChatUiState
    data class Error(val message: String) : AiChatUiState
}

sealed interface AiPlanUiState {
    data object Idle : AiPlanUiState
    data object Loading : AiPlanUiState
    data class Success(val plan: GeneratedWorkoutPlan) : AiPlanUiState
    data class Error(val message: String) : AiPlanUiState
}

sealed interface AiAdviceUiState {
    data object Idle : AiAdviceUiState
    data object Loading : AiAdviceUiState
    data class Success(val advice: GeneratedProgressAdvice) : AiAdviceUiState
    data class Error(val message: String) : AiAdviceUiState
}

data class ActiveWorkoutSession(
    val title: String = "Quick Strength Session",
    val category: WorkoutCategory = WorkoutCategory.STRENGTH,
    val elapsedSeconds: Long = 0L,
    val isRunning: Boolean = false,
    val restSecondsRemaining: Int = 0,
    val isResting: Boolean = false,
    val exercises: List<ExerciseEntry> = emptyList(),
    val distanceKm: Double = 0.0,
    val notes: String = ""
)

data class FitTrackDataBundle(
    val profile: UserProfile?,
    val workouts: List<WorkoutLog>,
    val templates: List<WorkoutTemplate>,
    val nutritionLogs: List<NutritionLog>,
    val customFoods: List<CustomFood>,
    val waterLogs: List<WaterLog>,
    val sleepLogs: List<SleepLog>,
    val bodyMetrics: List<BodyMetricLog>,
    val activityRecords: List<ActivityRecord>,
    val notifications: List<AppNotification>,
    val joinedChallengeIds: Set<String> = emptySet()
) {
    val todayKey: String get() = DateUtils.todayDateKey()

    val todayActivity: ActivityRecord?
        get() = activityRecords.firstOrNull { it.dateKey == todayKey }

    val todayWorkouts: List<WorkoutLog>
        get() = workouts.filter { it.dateKey == todayKey }

    val todayNutrition: List<NutritionLog>
        get() = nutritionLogs.filter { it.dateKey == todayKey }

    val todayWaterMl: Int
        get() = waterLogs.filter { it.dateKey == todayKey }.sumOf { it.amountMl.toInt() }

    val todaySleep: SleepLog?
        get() = sleepLogs.firstOrNull { it.dateKey == todayKey }

    val todaySteps: Int
        get() = todayActivity?.steps?.toInt() ?: 0

    val todayWorkoutMinutes: Int
        get() = (todayWorkouts.sumOf { it.durationSeconds } / 60L).toInt()

    val todayActiveMinutes: Int
        get() = (todayActivity?.activeMinutes?.toInt() ?: 0) + todayWorkoutMinutes

    val todayCaloriesBurned: Int
        get() = (todayActivity?.caloriesBurned?.toInt() ?: 0) + todayWorkouts.sumOf { it.caloriesBurned.toInt() }

    val todayDistanceKm: Double
        get() = (todayActivity?.walkingKm ?: 0.0) + (todayActivity?.runningKm ?: 0.0) + todayWorkouts.sumOf { it.distanceKm }

    val todayCaloriesConsumed: Int
        get() = todayNutrition.sumOf { it.calories.toInt() }

    val todayProteinG: Double get() = todayNutrition.sumOf { it.proteinG }
    val todayCarbsG: Double get() = todayNutrition.sumOf { it.carbsG }
    val todayFatG: Double get() = todayNutrition.sumOf { it.fatG }
    val todayFiberG: Double get() = todayNutrition.sumOf { it.fiberG }

    val personalRecords: List<PersonalRecord>
        get() {
            val map = linkedMapOf<String, PersonalRecord>()
            workouts.forEach { w ->
                w.exercises.forEach { ex ->
                    if (ex.weightKg > 0.0) {
                        val vol = ex.sets * ex.reps * ex.weightKg
                        val prev = map[ex.name]
                        if (prev == null || ex.weightKg > prev.bestWeightKg || vol > prev.bestVolumeKg) {
                            map[ex.name] = PersonalRecord(
                                exerciseName = ex.name,
                                bestWeightKg = maxOf(prev?.bestWeightKg ?: 0.0, ex.weightKg),
                                bestVolumeKg = maxOf(prev?.bestVolumeKg ?: 0.0, vol),
                                dateKey = w.dateKey
                            )
                        }
                    }
                }
            }
            return map.values.sortedByDescending { it.bestWeightKg }.take(8)
        }

    val currentStreakDays: Int
        get() {
            val activeDates = buildSet {
                workouts.forEach { if (it.dateKey.isNotBlank()) add(it.dateKey) }
                activityRecords.filter { it.steps >= 3000 || it.activeMinutes >= 15 }.forEach { add(it.dateKey) }
            }
            var streak = 0
            for (offset in 0..60) {
                val key = DateUtils.dateKeyDaysAgo(offset)
                if (key in activeDates) streak++ else if (offset > 0) break
            }
            return streak
        }

    val achievements: List<AchievementStatus>
        get() {
            val totalWorkouts = workouts.size
            val maxSteps = activityRecords.maxOfOrNull { it.steps.toInt() } ?: 0
            val waterGoal = profile?.dailyWaterGoalMl?.toInt() ?: 2500
            val daysHydrated = waterLogs.groupBy { it.dateKey }.count { (_, logs) -> logs.sumOf { it.amountMl } >= waterGoal }
            val sleepGoal = profile?.dailySleepGoalHours ?: 8.0
            val goodSleepDays = sleepLogs.count { it.durationHours >= sleepGoal - 0.5 }
            val streak = currentStreakDays

            return listOf(
                AchievementStatus(
                    id = "first_workout",
                    title = "First Workout",
                    description = "Complete and log your first workout session",
                    unlocked = totalWorkouts >= 1,
                    progressText = "${totalWorkouts.coerceAtMost(1)}/1 workout",
                    progressFraction = (totalWorkouts / 1f).coerceIn(0f, 1f)
                ),
                AchievementStatus(
                    id = "streak_7",
                    title = "7-Day Streak",
                    description = "Stay active for 7 consecutive days",
                    unlocked = streak >= 7,
                    progressText = "$streak/7 days",
                    progressFraction = (streak / 7f).coerceIn(0f, 1f)
                ),
                AchievementStatus(
                    id = "steps_10k",
                    title = "10K Steps",
                    description = "Reach 10,000 steps in a single day",
                    unlocked = maxSteps >= 10000,
                    progressText = "${maxSteps.coerceAtMost(10000)}/10,000 steps",
                    progressFraction = (maxSteps / 10000f).coerceIn(0f, 1f)
                ),
                AchievementStatus(
                    id = "workout_master",
                    title = "Workout Master",
                    description = "Log 10 total workouts in FitTrack",
                    unlocked = totalWorkouts >= 10,
                    progressText = "${totalWorkouts.coerceAtMost(10)}/10 workouts",
                    progressFraction = (totalWorkouts / 10f).coerceIn(0f, 1f)
                ),
                AchievementStatus(
                    id = "hydration_hero",
                    title = "Hydration Hero",
                    description = "Hit your daily water target on 3 days",
                    unlocked = daysHydrated >= 3,
                    progressText = "${daysHydrated.coerceAtMost(3)}/3 days",
                    progressFraction = (daysHydrated / 3f).coerceIn(0f, 1f)
                ),
                AchievementStatus(
                    id = "consistency_champion",
                    title = "Consistency Champion",
                    description = "Log restorative sleep on 5 nights",
                    unlocked = goodSleepDays >= 5,
                    progressText = "${goodSleepDays.coerceAtMost(5)}/5 nights",
                    progressFraction = (goodSleepDays / 5f).coerceIn(0f, 1f)
                ),
                AchievementStatus(
                    id = "macro_tracker",
                    title = "Macro Tracker",
                    description = "Log 10 balanced meals in Nutrition",
                    unlocked = nutritionLogs.size >= 10,
                    progressText = "${nutritionLogs.size.coerceAtMost(10)}/10 meals",
                    progressFraction = (nutritionLogs.size / 10f).coerceIn(0f, 1f)
                ),
                AchievementStatus(
                    id = "volume_titan",
                    title = "Volume Titan",
                    description = "Lift 5,000 kg cumulative workout volume",
                    unlocked = workouts.sumOf { it.totalVolumeKg } >= 5000.0,
                    progressText = "${workouts.sumOf { it.totalVolumeKg }.toInt().coerceAtMost(5000)}/5,000 kg",
                    progressFraction = (workouts.sumOf { it.totalVolumeKg }.toFloat() / 5000f).coerceIn(0f, 1f)
                )
            )
        }

    val challenges: List<FitnessChallenge>
        get() {
            val last7 = DateUtils.lastNDaysKeys(7).toSet()
            val last30 = DateUtils.lastNDaysKeys(30).toSet()
            val waterGoal = profile?.dailyWaterGoalMl?.toInt() ?: 2500

            val steps7d = activityRecords.filter { it.dateKey in last7 }.sumOf { it.steps.toInt() }
            val steps30d = activityRecords.filter { it.dateKey in last30 }.sumOf { it.steps.toInt() }
            val workouts7d = workouts.count { it.dateKey in last7 }
            val weeklyTarget = (profile?.weeklyWorkoutGoal?.toInt() ?: 4).coerceAtLeast(3)
            val waterDays7d = waterLogs.filter { it.dateKey in last7 }
                .groupBy { it.dateKey }
                .count { (_, logs) -> logs.sumOf { it.amountMl } >= waterGoal }
            val sleep7d = sleepLogs.count { it.dateKey in last7 && it.durationHours >= 7.0 }
            val volume30d = workouts.filter { it.dateKey in last30 }.sumOf { it.totalVolumeKg }.toInt()

            return listOf(
                FitnessChallenge(
                    id = "weekly_50k_steps",
                    title = "7-Day 50K Step Sprint",
                    description = "Accumulate 50,000 total steps over the last 7 days",
                    period = ChallengePeriod.WEEKLY,
                    targetValue = 50000,
                    currentValue = steps7d,
                    unitLabel = "steps",
                    isJoined = "weekly_50k_steps" in joinedChallengeIds
                ),
                FitnessChallenge(
                    id = "weekly_4_workouts",
                    title = "Weekly Training Target",
                    description = "Complete $weeklyTarget workout sessions this week",
                    period = ChallengePeriod.WEEKLY,
                    targetValue = weeklyTarget,
                    currentValue = workouts7d,
                    unitLabel = "workouts",
                    isJoined = "weekly_4_workouts" in joinedChallengeIds
                ),
                FitnessChallenge(
                    id = "weekly_hydration_5d",
                    title = "5-Day Hydration Streak",
                    description = "Meet your daily water target on 5 of the last 7 days",
                    period = ChallengePeriod.WEEKLY,
                    targetValue = 5,
                    currentValue = waterDays7d,
                    unitLabel = "days",
                    isJoined = "weekly_hydration_5d" in joinedChallengeIds
                ),
                FitnessChallenge(
                    id = "weekly_sleep_5n",
                    title = "Restorative Sleep Week",
                    description = "Log 7+ hours of sleep on 5 nights this week",
                    period = ChallengePeriod.WEEKLY,
                    targetValue = 5,
                    currentValue = sleep7d,
                    unitLabel = "nights",
                    isJoined = "weekly_sleep_5n" in joinedChallengeIds
                ),
                FitnessChallenge(
                    id = "monthly_volume_10k",
                    title = "10,000 kg Iron Volume",
                    description = "Lift 10,000 kg cumulative training volume in 30 days",
                    period = ChallengePeriod.MONTHLY,
                    targetValue = 10000,
                    currentValue = volume30d,
                    unitLabel = "kg",
                    isJoined = "monthly_volume_10k" in joinedChallengeIds
                ),
                FitnessChallenge(
                    id = "monthly_100k_steps",
                    title = "100K Step Club",
                    description = "Reach 100,000 steps across a rolling 30-day window",
                    period = ChallengePeriod.MONTHLY,
                    targetValue = 100000,
                    currentValue = steps30d,
                    unitLabel = "steps",
                    isJoined = "monthly_100k_steps" in joinedChallengeIds
                )
            )
        }
}

class FitTrackViewModel(
    private val repository: FitTrackRepository,
    private val aiCoachRepository: AiCoachRepository,
    private val preferencesManager: PreferencesManager,
    private val stepSensorManager: StepSensorManager,
    val currentUserId: String,
    initialDisplayName: String? = null,
    initialEmail: String? = null,
    initialPhotoUrl: String? = null
) : ViewModel() {

    private fun <T> Flow<T>.unwrapFirestoreErrors(): Flow<T> = this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Firestore stream error", rootError)
        throw rootError
    }

    private val coreBundleFlow = combine(
        repository.observeUserProfile(currentUserId),
        repository.observeWorkouts(currentUserId),
        repository.observeWorkoutTemplates(currentUserId),
        repository.observeNutritionLogs(currentUserId),
        repository.observeCustomFoods(currentUserId)
    ) { profile, workouts, templates, nutrition, customFoods ->
        CoreBundle(profile, workouts, templates, nutrition, customFoods)
    }

    private val wellnessBundleFlow = combine(
        repository.observeWaterLogs(currentUserId),
        repository.observeSleepLogs(currentUserId),
        repository.observeBodyMetrics(currentUserId),
        repository.observeActivityRecords(currentUserId),
        repository.observeNotifications(currentUserId)
    ) { water, sleep, body, activity, notifications ->
        WellnessBundle(water, sleep, body, activity, notifications)
    }

    val uiState: StateFlow<UiState<FitTrackDataBundle>> = combine(
        coreBundleFlow,
        wellnessBundleFlow,
        preferencesManager.joinedChallengesFlow
    ) { core, well, joinedIds ->
        if (!hasSyncedInitialCoachMode && core.profile != null) {
            hasSyncedInitialCoachMode = true
            _coachMode.value = when (core.profile.fitnessLevelEnum) {
                FitnessLevel.BEGINNER -> CoachMode.BEGINNER
                FitnessLevel.INTERMEDIATE -> {
                    if (core.profile.fitnessGoalEnum == FitnessGoal.LOSE_WEIGHT) CoachMode.WEIGHT_MANAGEMENT
                    else CoachMode.STRENGTH
                }
                FitnessLevel.ADVANCED, FitnessLevel.PROFESSIONAL -> CoachMode.ADVANCED
            }
        }
        FitTrackDataBundle(
            profile = core.profile,
            workouts = core.workouts,
            templates = core.templates,
            nutritionLogs = core.nutrition,
            customFoods = core.customFoods,
            waterLogs = well.water,
            sleepLogs = well.sleep,
            bodyMetrics = well.body,
            activityRecords = well.activity,
            notifications = well.notifications,
            joinedChallengeIds = joinedIds
        )
    }
        .map<FitTrackDataBundle, UiState<FitTrackDataBundle>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing FitTrack bundle", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load FitTrack data"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val themeMode: StateFlow<ThemeMode> = preferencesManager.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ThemeMode.DARK)

    val healthConnectPreferred: StateFlow<Boolean> = preferencesManager.healthConnectPreferredFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), true)

    private val _activeWorkout = MutableStateFlow<ActiveWorkoutSession?>(null)
    val activeWorkout: StateFlow<ActiveWorkoutSession?> = _activeWorkout.asStateFlow()

    private val _coachMode = MutableStateFlow(CoachMode.BEGINNER)
    val coachMode: StateFlow<CoachMode> = _coachMode.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<CoachChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<CoachChatMessage>> = _chatMessages.asStateFlow()

    private val _aiChatState = MutableStateFlow<AiChatUiState>(AiChatUiState.Idle)
    val aiChatState: StateFlow<AiChatUiState> = _aiChatState.asStateFlow()

    private val _aiPlanState = MutableStateFlow<AiPlanUiState>(AiPlanUiState.Idle)
    val aiPlanState: StateFlow<AiPlanUiState> = _aiPlanState.asStateFlow()

    private val _aiAdviceState = MutableStateFlow<AiAdviceUiState>(AiAdviceUiState.Idle)
    val aiAdviceState: StateFlow<AiAdviceUiState> = _aiAdviceState.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    private val _sensorState = MutableStateFlow<StepSensorState>(
        if (!stepSensorManager.hasActivityRecognitionPermission()) StepSensorState.PermissionRequired
        else if (!stepSensorManager.hasStepSensorHardware()) StepSensorState.HardwareUnavailable
        else StepSensorState.Active(0)
    )
    val sensorState: StateFlow<StepSensorState> = _sensorState.asStateFlow()

    private var timerJob: Job? = null
    private var sensorJob: Job? = null
    private var lastSyncedSensorSteps: Int = -1
    private var lastSensorSyncTimeMs: Long = 0L
    private var hasSyncedInitialCoachMode: Boolean = false

    init {
        viewModelScope.launch {
            repository.ensureInitialProfile(
                userId = currentUserId,
                displayName = initialDisplayName,
                email = initialEmail,
                photoUrl = initialPhotoUrl
            )
        }
        startStepSensorIfPermitted()
    }

    fun toggleChallengeJoined(challengeId: String) {
        viewModelScope.launch {
            preferencesManager.toggleChallengeJoined(challengeId)
        }
    }

    fun setHealthConnectPreferred(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setHealthConnectPreferred(enabled)
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun clearExportedJson() {
        _exportedJson.value = null
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesManager.setThemeMode(mode)
        }
    }

    fun refreshStepSensorOnResume() {
        if (stepSensorManager.hasActivityRecognitionPermission() &&
            stepSensorManager.hasStepSensorHardware() &&
            sensorJob?.isActive != true
        ) {
            startStepSensorIfPermitted()
        } else if (!stepSensorManager.hasActivityRecognitionPermission()) {
            _sensorState.value = StepSensorState.PermissionRequired
        }
    }

    fun startStepSensorIfPermitted() {
        sensorJob?.cancel()
        if (!stepSensorManager.hasActivityRecognitionPermission()) {
            _sensorState.value = StepSensorState.PermissionRequired
            return
        }
        if (!stepSensorManager.hasStepSensorHardware()) {
            _sensorState.value = StepSensorState.HardwareUnavailable
            return
        }
        sensorJob = viewModelScope.launch {
            stepSensorManager.observeRawStepCounter().collect { state ->
                _sensorState.value = state
                if (state is StepSensorState.Active && state.rawCumulativeSteps > 0) {
                    val today = DateUtils.todayDateKey()
                    val (baselineDate, baselineRaw) = preferencesManager.stepBaselineFlow.firstOrNull() ?: ("" to -1)
                    val effectiveBaseline = if (baselineDate != today || baselineRaw < 0 || baselineRaw > state.rawCumulativeSteps) {
                        preferencesManager.saveStepBaseline(today, state.rawCumulativeSteps)
                        state.rawCumulativeSteps
                    } else {
                        baselineRaw
                    }
                    val todaySensorSteps = (state.rawCumulativeSteps - effectiveBaseline).coerceAtLeast(0)
                    val currentBundle = (uiState.value as? UiState.Success)?.data
                    val existingSteps = currentBundle?.todayActivity?.steps?.toInt() ?: 0
                    val nowMs = System.currentTimeMillis()
                    val significantStepDelta = todaySensorSteps - lastSyncedSensorSteps >= 10 || nowMs - lastSensorSyncTimeMs >= 15_000L
                    if (todaySensorSteps > existingSteps && significantStepDelta) {
                        lastSyncedSensorSteps = todaySensorSteps
                        lastSensorSyncTimeMs = nowMs
                        val weightKg = currentBundle?.profile?.currentWeightKg ?: 70.0
                        val walkKm = (todaySensorSteps * 0.00075)
                        val activeMins = (todaySensorSteps / 100L).coerceAtLeast(1L)
                        val cals = ((todaySensorSteps * 0.04) * (weightKg / 70.0)).toLong()
                        repository.upsertDailyActivity(
                            userId = currentUserId,
                            dateKey = today,
                            steps = todaySensorSteps.toLong(),
                            walkingKm = walkKm,
                            runningKm = currentBundle?.todayActivity?.runningKm ?: 0.0,
                            activeMinutes = activeMins,
                            caloriesBurned = cals,
                            sourceType = ActivitySourceType.DEVICE_SENSOR
                        )
                    }
                }
            }
        }
    }

    // --- ONBOARDING & PROFILE ---
    fun completeOnboarding(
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
        unitSystem: UnitSystem,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val recommendedCals = when (fitnessGoal) {
                FitnessGoal.LOSE_WEIGHT -> 1850L
                FitnessGoal.BUILD_MUSCLE -> 2600L
                FitnessGoal.IMPROVE_ENDURANCE -> 2400L
                FitnessGoal.ATHLETIC_PERFORMANCE -> 2750L
                FitnessGoal.STAY_HEALTHY -> 2200L
            }
            val updates = mapOf(
                "displayName" to displayName.trim().ifBlank { "Athlete" }.take(80),
                "age" to age.coerceIn(13, 100).toLong(),
                "heightCm" to heightCm.coerceIn(100.0, 240.0),
                "currentWeightKg" to currentWeightKg.coerceIn(30.0, 300.0),
                "startingWeightKg" to currentWeightKg.coerceIn(30.0, 300.0),
                "targetWeightKg" to targetWeightKg.coerceIn(30.0, 300.0),
                "fitnessLevel" to fitnessLevel.name,
                "activityLevel" to activityLevel.name,
                "fitnessGoal" to fitnessGoal.name,
                "preferredWorkoutType" to preferredWorkoutType.trim().ifBlank { "Strength" }.take(50),
                "availableEquipment" to availableEquipment.trim().take(120),
                "workoutDaysPerWeek" to workoutDaysPerWeek.coerceIn(1, 7).toLong(),
                "weeklyWorkoutGoal" to workoutDaysPerWeek.coerceIn(1, 7).toLong(),
                "monthlyWorkoutGoal" to (workoutDaysPerWeek.coerceIn(1, 7) * 4).toLong(),
                "dailyCalorieGoal" to recommendedCals,
                "unitSystem" to unitSystem.name,
                "onboardingCompleted" to true
            )
            repository.updateUserProfile(currentUserId, updates)
                .onSuccess {
                    repository.addBodyMetricLog(
                        userId = currentUserId,
                        weightKg = currentWeightKg.coerceIn(30.0, 300.0),
                        waistCm = null,
                        chestCm = null,
                        armsCm = null,
                        bodyFatPercent = null,
                        notes = "Starting baseline"
                    )
                    onComplete()
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to save onboarding" }
        }
    }

    fun skipOnboarding() {
        viewModelScope.launch {
            repository.updateUserProfile(currentUserId, mapOf("onboardingCompleted" to true))
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to update profile" }
        }
    }

    fun updateProfileAndGoals(updates: Map<String, Any?>) {
        viewModelScope.launch {
            repository.updateUserProfile(currentUserId, updates)
                .onSuccess { _actionMessage.value = "Goals & profile saved" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to update profile" }
        }
    }

    // --- LIVE WORKOUT SESSION & WORKOUT LOGGING ---
    fun startWorkoutSession(
        title: String,
        category: WorkoutCategory,
        exercises: List<ExerciseEntry>
    ) {
        _activeWorkout.value = ActiveWorkoutSession(
            title = title,
            category = category,
            elapsedSeconds = 0L,
            isRunning = true,
            exercises = exercises
        )
        startTimerLoop()
    }

    fun toggleWorkoutPause() {
        val current = _activeWorkout.value ?: return
        val nextRunning = !current.isRunning
        _activeWorkout.value = current.copy(isRunning = nextRunning)
        if (nextRunning) startTimerLoop()
    }

    fun startRestTimer(seconds: Int = 60) {
        val current = _activeWorkout.value ?: return
        _activeWorkout.value = current.copy(restSecondsRemaining = seconds, isResting = true)
        startTimerLoop()
    }

    fun cancelRestTimer() {
        val current = _activeWorkout.value ?: return
        _activeWorkout.value = current.copy(restSecondsRemaining = 0, isResting = false)
    }

    fun updateActiveExercises(exercises: List<ExerciseEntry>) {
        val current = _activeWorkout.value ?: return
        _activeWorkout.value = current.copy(exercises = exercises)
    }

    fun updateActiveNotesAndDistance(notes: String, distanceKm: Double) {
        val current = _activeWorkout.value ?: return
        _activeWorkout.value = current.copy(notes = notes, distanceKm = distanceKm)
    }

    fun discardActiveWorkout() {
        timerJob?.cancel()
        _activeWorkout.value = null
    }

    private fun startTimerLoop() {
        if (timerJob?.isActive == true) return
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val session = _activeWorkout.value ?: break
                if (!session.isRunning && !session.isResting) continue
                val nextElapsed = if (session.isRunning) session.elapsedSeconds + 1L else session.elapsedSeconds
                val nextRest = if (session.isResting && session.restSecondsRemaining > 1) {
                    session.restSecondsRemaining - 1
                } else {
                    0
                }
                val stillResting = session.isResting && nextRest > 0
                _activeWorkout.value = session.copy(
                    elapsedSeconds = nextElapsed,
                    restSecondsRemaining = nextRest,
                    isResting = stillResting
                )
            }
        }
    }

    fun finishActiveWorkout(context: Context, saveAsTemplate: Boolean = false) {
        val session = _activeWorkout.value ?: return
        timerJob?.cancel()
        val bundle = (uiState.value as? UiState.Success)?.data
        val weightKg = bundle?.profile?.currentWeightKg ?: 70.0
        val met = when (session.category) {
            WorkoutCategory.RUNNING, WorkoutCategory.HIIT -> 9.0
            WorkoutCategory.CYCLING, WorkoutCategory.SWIMMING -> 8.0
            WorkoutCategory.STRENGTH, WorkoutCategory.BODYBUILDING -> 6.0
            WorkoutCategory.YOGA, WorkoutCategory.MOBILITY -> 3.2
            else -> 5.0
        }
        val durationHours = (session.elapsedSeconds.coerceAtLeast(60L)) / 3600.0
        val estimatedCals = (met * weightKg * durationHours).toLong().coerceIn(25L, 3000L)

        viewModelScope.launch {
            repository.addWorkoutLog(
                userId = currentUserId,
                title = session.title,
                category = session.category,
                durationSeconds = session.elapsedSeconds.coerceAtLeast(60L),
                caloriesBurned = estimatedCals,
                exercises = session.exercises,
                distanceKm = session.distanceKm,
                notes = session.notes.ifBlank { null },
                savedAsTemplate = saveAsTemplate
            ).onSuccess {
                if (saveAsTemplate && session.exercises.isNotEmpty()) {
                    repository.saveWorkoutTemplate(
                        userId = currentUserId,
                        name = session.title,
                        category = session.category,
                        difficulty = bundle?.profile?.fitnessLevel ?: "BEGINNER",
                        estimatedMinutes = (session.elapsedSeconds / 60L).coerceIn(5L, 240L),
                        exercises = session.exercises
                    )
                }
                val msg = "Finished ${session.title} • $estimatedCals kcal burned"
                repository.addNotification(
                    userId = currentUserId,
                    title = "Workout Complete",
                    message = msg,
                    category = NotificationCategory.WORKOUT
                )
                if (bundle?.profile?.workoutRemindersEnabled == true) {
                    NotificationHelper.postNotification(context, "Workout Complete", msg)
                }
                if ((bundle?.workouts?.size ?: 0) == 0) {
                    repository.addNotification(
                        userId = currentUserId,
                        title = "Achievement Unlocked: First Workout",
                        message = "You completed your first FitTrack training session!",
                        category = NotificationCategory.ACHIEVEMENT
                    )
                }
                _activeWorkout.value = null
                _actionMessage.value = msg
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to save workout"
            }
        }
    }

    fun logQuickWorkout(
        title: String,
        category: WorkoutCategory,
        durationMinutes: Int,
        caloriesBurned: Int,
        exercises: List<ExerciseEntry>,
        distanceKm: Double,
        notes: String?
    ) {
        viewModelScope.launch {
            repository.addWorkoutLog(
                userId = currentUserId,
                title = title,
                category = category,
                durationSeconds = durationMinutes.coerceIn(1, 600) * 60L,
                caloriesBurned = caloriesBurned.coerceIn(10, 5000).toLong(),
                exercises = exercises,
                distanceKm = distanceKm,
                notes = notes
            ).onSuccess {
                _actionMessage.value = "Logged $title"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to log workout"
            }
        }
    }

    fun deleteWorkout(workoutId: String) {
        viewModelScope.launch {
            repository.deleteWorkout(currentUserId, workoutId)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to delete workout" }
        }
    }

    fun createWorkoutTemplate(
        name: String,
        category: WorkoutCategory,
        difficulty: String,
        estimatedMinutes: Int,
        exercises: List<ExerciseEntry>
    ) {
        viewModelScope.launch {
            repository.saveWorkoutTemplate(
                userId = currentUserId,
                name = name,
                category = category,
                difficulty = difficulty,
                estimatedMinutes = estimatedMinutes.toLong(),
                exercises = exercises
            ).onSuccess { _actionMessage.value = "Template '$name' saved" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to save template" }
        }
    }

    fun deleteTemplate(templateId: String) {
        viewModelScope.launch {
            repository.deleteWorkoutTemplate(currentUserId, templateId)
        }
    }

    // --- NUTRITION ---
    fun logFood(
        mealType: MealType,
        foodName: String,
        servingLabel: String,
        servings: Double,
        caloriesPerServing: Int,
        proteinPerServing: Double,
        carbsPerServing: Double,
        fatPerServing: Double,
        fiberPerServing: Double,
        sourceType: NutritionSourceType
    ) {
        viewModelScope.launch {
            val s = servings.coerceIn(0.1, 20.0)
            repository.addNutritionLog(
                userId = currentUserId,
                mealType = mealType.name,
                foodName = foodName,
                servingLabel = servingLabel,
                servings = s,
                calories = (caloriesPerServing * s).toLong(),
                proteinG = proteinPerServing * s,
                carbsG = carbsPerServing * s,
                fatG = fatPerServing * s,
                fiberG = fiberPerServing * s,
                sourceType = sourceType
            ).onSuccess { _actionMessage.value = "Added $foodName to ${mealType.label}" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to log meal" }
        }
    }

    fun saveCustomFood(
        name: String,
        servingLabel: String,
        calories: Int,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        fiberG: Double
    ) {
        viewModelScope.launch {
            repository.addCustomFood(
                userId = currentUserId,
                name = name,
                servingLabel = servingLabel,
                calories = calories.toLong(),
                proteinG = proteinG,
                carbsG = carbsG,
                fatG = fatG,
                fiberG = fiberG
            ).onSuccess { _actionMessage.value = "Saved custom food '$name'" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to save custom food" }
        }
    }

    fun deleteNutritionLog(logId: String) {
        viewModelScope.launch {
            repository.deleteNutritionLog(currentUserId, logId)
        }
    }

    // --- WATER ---
    fun addWater(amountMl: Int) {
        viewModelScope.launch {
            repository.addWaterLog(currentUserId, amountMl.toLong())
                .onSuccess { _actionMessage.value = "+${amountMl} ml logged" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to log water" }
        }
    }

    fun deleteWaterLog(logId: String) {
        viewModelScope.launch {
            repository.deleteWaterLog(currentUserId, logId)
        }
    }

    // --- SLEEP ---
    fun addSleep(
        bedtimeLabel: String,
        wakeTimeLabel: String,
        durationHours: Double,
        qualityRating: Int,
        notes: String?
    ) {
        viewModelScope.launch {
            repository.addSleepLog(
                userId = currentUserId,
                bedtimeLabel = bedtimeLabel,
                wakeTimeLabel = wakeTimeLabel,
                durationHours = durationHours,
                qualityRating = qualityRating.toLong(),
                notes = notes
            ).onSuccess { _actionMessage.value = "Logged ${durationHours}h sleep" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to log sleep" }
        }
    }

    fun deleteSleepLog(logId: String) {
        viewModelScope.launch {
            repository.deleteSleepLog(currentUserId, logId)
        }
    }

    // --- BODY METRICS ---
    fun logBodyMetrics(
        weightKg: Double,
        waistCm: Double?,
        chestCm: Double?,
        armsCm: Double?,
        bodyFatPercent: Double?,
        notes: String?
    ) {
        viewModelScope.launch {
            repository.addBodyMetricLog(
                userId = currentUserId,
                weightKg = weightKg,
                waistCm = waistCm,
                chestCm = chestCm,
                armsCm = armsCm,
                bodyFatPercent = bodyFatPercent,
                notes = notes
            ).onSuccess { _actionMessage.value = "Body measurement logged" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to log measurement" }
        }
    }

    fun deleteBodyMetric(logId: String) {
        viewModelScope.launch {
            repository.deleteBodyMetricLog(currentUserId, logId)
        }
    }

    // --- MANUAL ACTIVITY LOGGING ---
    fun logManualActivity(
        steps: Int,
        walkingKm: Double,
        runningKm: Double,
        activeMinutes: Int,
        caloriesBurned: Int,
        dateKey: String = DateUtils.todayDateKey()
    ) {
        viewModelScope.launch {
            repository.upsertDailyActivity(
                userId = currentUserId,
                dateKey = dateKey,
                steps = steps.toLong(),
                walkingKm = walkingKm,
                runningKm = runningKm,
                activeMinutes = activeMinutes.toLong(),
                caloriesBurned = caloriesBurned.toLong(),
                sourceType = ActivitySourceType.MANUAL
            ).onSuccess {
                if (steps >= 10000) {
                    repository.addNotification(
                        userId = currentUserId,
                        title = "10K Steps Reached!",
                        message = "You hit $steps steps on $dateKey.",
                        category = NotificationCategory.ACHIEVEMENT
                    )
                }
                _actionMessage.value = "Activity updated"
            }.onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to save activity" }
        }
    }

    fun deleteActivityRecord(dateKey: String) {
        viewModelScope.launch {
            repository.deleteDailyActivity(currentUserId, dateKey)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to delete activity" }
        }
    }

    // --- NOTIFICATIONS ---
    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(currentUserId, notificationId)
        }
    }

    fun deleteNotification(notificationId: String) {
        viewModelScope.launch {
            repository.deleteNotification(currentUserId, notificationId)
        }
    }

    fun triggerSampleReminderCheck(context: Context) {
        val bundle = (uiState.value as? UiState.Success)?.data ?: return
        val waterGoal = bundle.profile?.dailyWaterGoalMl?.toInt() ?: 2500
        if (bundle.profile?.hydrationRemindersEnabled == true && bundle.todayWaterMl < waterGoal) {
            val remaining = waterGoal - bundle.todayWaterMl
            val msg = "You have $remaining ml left to reach today's hydration target."
            viewModelScope.launch {
                repository.addNotification(
                    userId = currentUserId,
                    title = "Hydration Reminder",
                    message = msg,
                    category = NotificationCategory.HYDRATION
                )
            }
            NotificationHelper.postNotification(context, "Hydration Reminder", msg)
            _actionMessage.value = "Reminder added to Notification Center"
        } else {
            _actionMessage.value = "All daily hydration goals are on track!"
        }
    }

    // --- DATA EXPORT & ACCOUNT DELETION ---
    fun exportUserData() {
        viewModelScope.launch {
            repository.exportUserDataJson(currentUserId)
                .onSuccess { _exportedJson.value = it }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Export failed" }
        }
    }

    fun deleteAccountData(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteAllUserData(currentUserId)
                .onSuccess { onDeleted() }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Account deletion failed" }
        }
    }

    // --- AI COACH ---
    fun setCoachMode(mode: CoachMode) {
        _coachMode.value = mode
    }

    fun clearChatHistory() {
        _chatMessages.value = emptyList()
        _aiChatState.value = AiChatUiState.Idle
    }

    private fun buildUserContextSummary(): String {
        val bundle = (uiState.value as? UiState.Success)?.data
        val p = bundle?.profile
        if (bundle == null || p == null) return "New user profile loading."
        val bmi = UnitConversions.calculateBmi(p.currentWeightKg, p.heightCm)
        val recentWorkouts = bundle.workouts.take(5).joinToString("; ") {
            "${it.dateKey}: ${it.title} (${it.categoryEnum.label}, ${it.durationSeconds / 60}m, ${it.caloriesBurned} kcal)"
        }.ifBlank { "No workouts logged yet" }
        val avgSleep = if (bundle.sleepLogs.isNotEmpty()) {
            val avg = bundle.sleepLogs.take(7).map { it.durationHours }.average()
            String.format(Locale.US, "%.1fh", avg)
        } else "No sleep logged"

        return """
            Name: ${p.displayName} | Age: ${p.age} | Height: ${p.heightCm} cm | Weight: ${p.currentWeightKg} kg (Target: ${p.targetWeightKg} kg, BMI: $bmi)
            Experience: ${p.fitnessLevelEnum.label} | Activity: ${p.activityLevelEnum.label} | Primary Goal: ${p.fitnessGoalEnum.label}
            Preferred Workout: ${p.preferredWorkoutType} | Equipment: ${p.availableEquipment} | Availability: ${p.workoutDaysPerWeek} days/wk
            Today: ${bundle.todaySteps} steps / ${p.dailyStepGoal} goal | ${bundle.todayCaloriesConsumed} kcal eaten / ${p.dailyCalorieGoal} goal | Protein ${bundle.todayProteinG.toInt()}g / ${p.dailyProteinGoalG}g | Water ${bundle.todayWaterMl}ml / ${p.dailyWaterGoalMl}ml
            Streak: ${bundle.currentStreakDays} days | Avg Sleep (7d): $avgSleep
            Recent Workouts: $recentWorkouts
        """.trimIndent()
    }

    fun sendCoachMessage(prompt: String) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank()) return
        val mode = _coachMode.value
        val priorHistory = _chatMessages.value
        val userMsg = CoachChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isFromUser = true,
            text = cleanPrompt,
            mode = mode
        )
        _chatMessages.value = priorHistory + userMsg
        _aiChatState.value = AiChatUiState.Loading

        viewModelScope.launch {
            try {
                val reply = aiCoachRepository.streamCoachReply(
                    mode = mode,
                    userContextSummary = buildUserContextSummary(),
                    priorHistory = priorHistory,
                    userPrompt = cleanPrompt,
                    onPartialText = { partial ->
                        _aiChatState.value = AiChatUiState.Streaming(partial)
                    }
                )
                if (reply.isNotBlank()) {
                    val botMsg = CoachChatMessage(
                        id = "m_${System.currentTimeMillis()}",
                        isFromUser = false,
                        text = reply,
                        mode = mode
                    )
                    _chatMessages.update { it + botMsg }
                    _aiChatState.value = AiChatUiState.Ready(reply)
                } else {
                    _aiChatState.value = AiChatUiState.Error("Coach returned an empty response. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Coach timed out", e)
                _aiChatState.value = AiChatUiState.Error("Coach response timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Coach failed", e)
                _aiChatState.value = AiChatUiState.Error(e.localizedMessage ?: "AI Coach request failed.")
            }
        }
    }

    fun generateStructuredPlan(focusRequest: String) {
        val cleanRequest = focusRequest.trim().ifBlank { "Balanced full-body workout for today" }
        val mode = _coachMode.value
        val bundle = (uiState.value as? UiState.Success)?.data
        val fitnessLevel = bundle?.profile?.fitnessLevelEnum ?: FitnessLevel.BEGINNER
        _aiPlanState.value = AiPlanUiState.Loading
        viewModelScope.launch {
            try {
                val plan = aiCoachRepository.generateStructuredWorkoutPlan(
                    mode = mode,
                    fitnessLevel = fitnessLevel,
                    userContextSummary = buildUserContextSummary(),
                    focusRequest = cleanRequest
                )
                _aiPlanState.value = AiPlanUiState.Success(plan)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Structured plan timed out", e)
                _aiPlanState.value = AiPlanUiState.Error("Plan generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Structured plan failed", e)
                _aiPlanState.value = AiPlanUiState.Error(e.localizedMessage ?: "Failed to generate workout plan.")
            }
        }
    }

    fun generateProgressSuggestions() {
        val mode = _coachMode.value
        val bundle = (uiState.value as? UiState.Success)?.data
        val fitnessLevel = bundle?.profile?.fitnessLevelEnum ?: FitnessLevel.BEGINNER
        val fitnessGoal = bundle?.profile?.fitnessGoalEnum ?: FitnessGoal.STAY_HEALTHY
        _aiAdviceState.value = AiAdviceUiState.Loading
        viewModelScope.launch {
            try {
                val advice = aiCoachRepository.generateProgressSuggestions(
                    mode = mode,
                    fitnessLevel = fitnessLevel,
                    fitnessGoal = fitnessGoal,
                    userContextSummary = buildUserContextSummary()
                )
                _aiAdviceState.value = AiAdviceUiState.Success(advice)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Progress suggestions timed out", e)
                _aiAdviceState.value = AiAdviceUiState.Error("Progress suggestions timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Progress suggestions failed", e)
                _aiAdviceState.value = AiAdviceUiState.Error(e.localizedMessage ?: "Failed to generate progress suggestions.")
            }
        }
    }

    fun saveGeneratedPlanAsTemplate(plan: GeneratedWorkoutPlan) {
        createWorkoutTemplate(
            name = plan.planTitle,
            category = WorkoutCategory.STRENGTH,
            difficulty = plan.targetLevel.uppercase().let {
                if (it in listOf("BEGINNER", "INTERMEDIATE", "ADVANCED")) it else "BEGINNER"
            },
            estimatedMinutes = 40,
            exercises = plan.exercises
        )
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        sensorJob?.cancel()
    }
}

private data class CoreBundle(
    val profile: UserProfile?,
    val workouts: List<WorkoutLog>,
    val templates: List<WorkoutTemplate>,
    val nutrition: List<NutritionLog>,
    val customFoods: List<CustomFood>
)

private data class WellnessBundle(
    val water: List<WaterLog>,
    val sleep: List<SleepLog>,
    val body: List<BodyMetricLog>,
    val activity: List<ActivityRecord>,
    val notifications: List<AppNotification>
)
