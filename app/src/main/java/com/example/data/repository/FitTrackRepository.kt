package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.DateUtils
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.ActivityRecord
import com.example.data.model.ActivitySourceType
import com.example.data.model.AppNotification
import com.example.data.model.BodyMetricLog
import com.example.data.model.CustomFood
import com.example.data.model.ExerciseEntry
import com.example.data.model.NotificationCategory
import com.example.data.model.NutritionLog
import com.example.data.model.NutritionSourceType
import com.example.data.model.SleepLog
import com.example.data.model.SleepSourceType
import com.example.data.model.UserProfile
import com.example.data.model.WaterLog
import com.example.data.model.WorkoutCategory
import com.example.data.model.WorkoutLog
import com.example.data.model.WorkoutTemplate
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private val DOC_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
private val DATE_KEY_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

class FitTrackRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        }
        return uid
    }

    private fun requireValidDocId(docId: String, label: String = "document ID"): String {
        require(DOC_ID_REGEX.matches(docId)) { "Invalid $label." }
        return docId
    }

    private fun requireValidDateKey(dateKey: String): String {
        require(DATE_KEY_REGEX.matches(dateKey)) { "Invalid date key format." }
        return dateKey
    }

    private fun sanitizePhotoUrl(rawUrl: String?): String? {
        val trimmed = rawUrl?.trim()?.take(500)?.ifBlank { null } ?: return null
        val lower = trimmed.lowercase(Locale.US)
        return if (lower.startsWith("https://") || lower.startsWith("content://")) trimmed else null
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeSubcollection(
        userId: String,
        subcollection: String,
        orderField: String = "createdAt",
        descending: Boolean = true,
        limitCount: Long = 100L,
        mapper: (DocumentSnapshot) -> T?
    ): Flow<List<T>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/$subcollection"
        val query = userDoc(uid).collection(subcollection)
            .orderBy(orderField, if (descending) Query.Direction.DESCENDING else Query.Direction.ASCENDING)
            .limit(limitCount)

        emitAll(
            query.snapshots()
                .map { snapshot -> snapshot.documents.mapNotNull(mapper) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeWorkouts(userId: String): Flow<List<WorkoutLog>> =
        observeSubcollection(userId, "workouts", limitCount = 120L) { doc ->
            doc.toObject(WorkoutLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeWorkoutTemplates(userId: String): Flow<List<WorkoutTemplate>> =
        observeSubcollection(userId, "workoutTemplates", limitCount = 60L) { doc ->
            doc.toObject(WorkoutTemplate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeNutritionLogs(userId: String): Flow<List<NutritionLog>> =
        observeSubcollection(userId, "nutritionLogs", limitCount = 150L) { doc ->
            doc.toObject(NutritionLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeCustomFoods(userId: String): Flow<List<CustomFood>> =
        observeSubcollection(userId, "customFoods", limitCount = 80L) { doc ->
            doc.toObject(CustomFood::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeWaterLogs(userId: String): Flow<List<WaterLog>> =
        observeSubcollection(userId, "waterLogs", limitCount = 120L) { doc ->
            doc.toObject(WaterLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeSleepLogs(userId: String): Flow<List<SleepLog>> =
        observeSubcollection(userId, "sleepLogs", limitCount = 90L) { doc ->
            doc.toObject(SleepLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeBodyMetrics(userId: String): Flow<List<BodyMetricLog>> =
        observeSubcollection(userId, "bodyLogs", limitCount = 90L) { doc ->
            doc.toObject(BodyMetricLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeActivityRecords(userId: String): Flow<List<ActivityRecord>> =
        observeSubcollection(userId, "activityLogs", orderField = "dateKey", limitCount = 90L) { doc ->
            doc.toObject(ActivityRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> =
        observeSubcollection(userId, "notifications", limitCount = 60L) { doc ->
            doc.toObject(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    suspend fun ensureInitialProfile(
        userId: String,
        displayName: String?,
        email: String?,
        photoUrl: String?
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val snap = userDoc(uid).get().await()
            if (!snap.exists()) {
                val safeName = displayName?.trim()?.take(80)?.ifBlank { "Athlete" } ?: "Athlete"
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email?.take(120),
                    "photoUrl" to sanitizePhotoUrl(photoUrl),
                    "age" to 28L,
                    "heightCm" to 172.0,
                    "currentWeightKg" to 70.0,
                    "startingWeightKg" to 70.0,
                    "targetWeightKg" to 68.0,
                    "fitnessLevel" to "BEGINNER",
                    "activityLevel" to "MODERATE",
                    "fitnessGoal" to "STAY_HEALTHY",
                    "preferredWorkoutType" to "Strength",
                    "availableEquipment" to "Dumbbells, Bodyweight",
                    "workoutDaysPerWeek" to 3L,
                    "dailyStepGoal" to 10000L,
                    "dailyCalorieGoal" to 2200L,
                    "dailyBurnGoal" to 500L,
                    "dailyWaterGoalMl" to 2500L,
                    "dailySleepGoalHours" to 8.0,
                    "dailyProteinGoalG" to 140L,
                    "dailyCarbsGoalG" to 230L,
                    "dailyFatGoalG" to 70L,
                    "weeklyWorkoutGoal" to 4L,
                    "monthlyWorkoutGoal" to 16L,
                    "unitSystem" to "METRIC",
                    "workoutRemindersEnabled" to true,
                    "hydrationRemindersEnabled" to true,
                    "goalRemindersEnabled" to true,
                    "onboardingCompleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                userDoc(uid).set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(userId: String, updates: Map<String, Any?>): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val filtered = updates.toMutableMap().apply {
                remove("userId")
                remove("createdAt")
                remove("id")
                if (containsKey("photoUrl")) {
                    val safePhoto = sanitizePhotoUrl(this["photoUrl"] as? String)
                    if (safePhoto != null) put("photoUrl", safePhoto) else remove("photoUrl")
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null } as Map<String, Any>
            userDoc(uid).update(filtered).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addWorkoutLog(
        userId: String,
        title: String,
        category: WorkoutCategory,
        durationSeconds: Long,
        caloriesBurned: Long,
        exercises: List<ExerciseEntry>,
        distanceKm: Double = 0.0,
        notes: String? = null,
        dateKey: String = DateUtils.todayDateKey(),
        savedAsTemplate: Boolean = false
    ): Result<String> {
        var docPath = "users/$userId/workouts"
        return try {
            val uid = requireUserId(userId)
            val validDateKey = requireValidDateKey(dateKey)
            val cleanTitle = title.trim().ifBlank { category.label }.take(100)
            val boundedExercises = exercises.take(30)
            val totalVolume = boundedExercises.sumOf { it.sets * it.reps * it.weightKg }
            val totalSets = boundedExercises.sumOf { it.sets }
            val exerciseMaps = boundedExercises.map {
                mapOf(
                    "name" to it.name.take(80),
                    "muscleGroup" to it.muscleGroup.take(40),
                    "sets" to it.sets.coerceIn(1L, 50L),
                    "reps" to it.reps.coerceIn(1L, 500L),
                    "weightKg" to it.weightKg.coerceIn(0.0, 1000.0)
                )
            }
            val docRef = userDoc(uid).collection("workouts").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "category" to category.name,
                "dateKey" to validDateKey,
                "durationSeconds" to durationSeconds.coerceIn(0L, 86400L),
                "caloriesBurned" to caloriesBurned.coerceIn(0L, 10000L),
                "totalVolumeKg" to totalVolume.coerceIn(0.0, 500000.0),
                "distanceKm" to distanceKm.coerceIn(0.0, 500.0),
                "exerciseCount" to boundedExercises.size.toLong(),
                "totalSets" to totalSets.coerceIn(0L, 500L),
                "exercises" to exerciseMaps,
                "notes" to notes?.trim()?.take(500)?.ifBlank { null },
                "savedAsTemplate" to savedAsTemplate,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkout(userId: String, workoutId: String): Result<Unit> {
        val path = "users/$userId/workouts/$workoutId"
        return try {
            val uid = requireUserId(userId)
            val safeId = requireValidDocId(workoutId, "workout ID")
            userDoc(uid).collection("workouts").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveWorkoutTemplate(
        userId: String,
        name: String,
        category: WorkoutCategory,
        difficulty: String,
        estimatedMinutes: Long,
        exercises: List<ExerciseEntry>
    ): Result<String> {
        var docPath = "users/$userId/workoutTemplates"
        return try {
            val uid = requireUserId(userId)
            require(exercises.isNotEmpty()) { "Template must include at least one exercise." }
            val bounded = exercises.take(30).map {
                mapOf(
                    "name" to it.name.take(80),
                    "muscleGroup" to it.muscleGroup.take(40),
                    "sets" to it.sets.coerceIn(1L, 50L),
                    "reps" to it.reps.coerceIn(1L, 500L),
                    "weightKg" to it.weightKg.coerceIn(0.0, 1000.0)
                )
            }
            val safeDifficulty = if (difficulty in listOf("BEGINNER", "INTERMEDIATE", "ADVANCED")) difficulty else "BEGINNER"
            val docRef = userDoc(uid).collection("workoutTemplates").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to name.trim().ifBlank { "Custom Workout" }.take(100),
                "category" to category.name,
                "difficulty" to safeDifficulty,
                "estimatedMinutes" to estimatedMinutes.coerceIn(5L, 300L),
                "exercises" to bounded,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkoutTemplate(userId: String, templateId: String): Result<Unit> {
        val path = "users/$userId/workoutTemplates/$templateId"
        return try {
            val uid = requireUserId(userId)
            val safeId = requireValidDocId(templateId, "template ID")
            userDoc(uid).collection("workoutTemplates").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addNutritionLog(
        userId: String,
        mealType: String,
        foodName: String,
        servingLabel: String,
        servings: Double,
        calories: Long,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        fiberG: Double,
        sourceType: NutritionSourceType,
        dateKey: String = DateUtils.todayDateKey()
    ): Result<String> {
        var docPath = "users/$userId/nutritionLogs"
        return try {
            val uid = requireUserId(userId)
            val validDateKey = requireValidDateKey(dateKey)
            val docRef = userDoc(uid).collection("nutritionLogs").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to validDateKey,
                "mealType" to mealType,
                "foodName" to foodName.trim().ifBlank { "Food" }.take(100),
                "servingLabel" to servingLabel.trim().ifBlank { "1 serving" }.take(60),
                "servings" to servings.coerceIn(0.1, 50.0),
                "calories" to calories.coerceIn(0L, 10000L),
                "proteinG" to proteinG.coerceIn(0.0, 500.0),
                "carbsG" to carbsG.coerceIn(0.0, 1000.0),
                "fatG" to fatG.coerceIn(0.0, 500.0),
                "fiberG" to fiberG.coerceIn(0.0, 200.0),
                "sourceType" to sourceType.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNutritionLog(userId: String, logId: String): Result<Unit> {
        val path = "users/$userId/nutritionLogs/$logId"
        return try {
            val uid = requireUserId(userId)
            val safeId = requireValidDocId(logId, "nutrition log ID")
            userDoc(uid).collection("nutritionLogs").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addCustomFood(
        userId: String,
        name: String,
        servingLabel: String,
        calories: Long,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        fiberG: Double
    ): Result<String> {
        var docPath = "users/$userId/customFoods"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("customFoods").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to name.trim().ifBlank { "Custom Meal" }.take(100),
                "servingLabel" to servingLabel.trim().ifBlank { "1 serving" }.take(60),
                "calories" to calories.coerceIn(0L, 5000L),
                "proteinG" to proteinG.coerceIn(0.0, 500.0),
                "carbsG" to carbsG.coerceIn(0.0, 1000.0),
                "fatG" to fatG.coerceIn(0.0, 500.0),
                "fiberG" to fiberG.coerceIn(0.0, 200.0),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addWaterLog(
        userId: String,
        amountMl: Long,
        dateKey: String = DateUtils.todayDateKey()
    ): Result<String> {
        var docPath = "users/$userId/waterLogs"
        return try {
            val uid = requireUserId(userId)
            val validDateKey = requireValidDateKey(dateKey)
            val docRef = userDoc(uid).collection("waterLogs").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to validDateKey,
                "amountMl" to amountMl.coerceIn(1L, 5000L),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWaterLog(userId: String, logId: String): Result<Unit> {
        val path = "users/$userId/waterLogs/$logId"
        return try {
            val uid = requireUserId(userId)
            val safeId = requireValidDocId(logId, "water log ID")
            userDoc(uid).collection("waterLogs").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addSleepLog(
        userId: String,
        bedtimeLabel: String,
        wakeTimeLabel: String,
        durationHours: Double,
        qualityRating: Long,
        notes: String?,
        sourceType: SleepSourceType = SleepSourceType.MANUAL,
        dateKey: String = DateUtils.todayDateKey()
    ): Result<String> {
        var docPath = "users/$userId/sleepLogs"
        return try {
            val uid = requireUserId(userId)
            val validDateKey = requireValidDateKey(dateKey)
            val docRef = userDoc(uid).collection("sleepLogs").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to validDateKey,
                "bedtimeLabel" to bedtimeLabel.trim().take(20),
                "wakeTimeLabel" to wakeTimeLabel.trim().take(20),
                "durationHours" to durationHours.coerceIn(0.5, 24.0),
                "qualityRating" to qualityRating.coerceIn(1L, 5L),
                "sourceType" to sourceType.name,
                "notes" to notes?.trim()?.take(400)?.ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSleepLog(userId: String, logId: String): Result<Unit> {
        val path = "users/$userId/sleepLogs/$logId"
        return try {
            val uid = requireUserId(userId)
            val safeId = requireValidDocId(logId, "sleep log ID")
            userDoc(uid).collection("sleepLogs").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addBodyMetricLog(
        userId: String,
        weightKg: Double,
        waistCm: Double?,
        chestCm: Double?,
        armsCm: Double?,
        bodyFatPercent: Double?,
        notes: String?,
        dateKey: String = DateUtils.todayDateKey()
    ): Result<String> {
        var docPath = "users/$userId/bodyLogs"
        return try {
            val uid = requireUserId(userId)
            val validDateKey = requireValidDateKey(dateKey)
            val boundedWeight = weightKg.coerceIn(20.0, 400.0)
            val docRef = userDoc(uid).collection("bodyLogs").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to validDateKey,
                "weightKg" to boundedWeight,
                "waistCm" to waistCm?.coerceIn(30.0, 250.0),
                "chestCm" to chestCm?.coerceIn(40.0, 250.0),
                "armsCm" to armsCm?.coerceIn(15.0, 100.0),
                "bodyFatPercent" to bodyFatPercent?.coerceIn(2.0, 70.0),
                "notes" to notes?.trim()?.take(300)?.ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            userDoc(uid).update(
                mapOf(
                    "currentWeightKg" to boundedWeight,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBodyMetricLog(userId: String, logId: String): Result<Unit> {
        val path = "users/$userId/bodyLogs/$logId"
        return try {
            val uid = requireUserId(userId)
            val safeId = requireValidDocId(logId, "body log ID")
            userDoc(uid).collection("bodyLogs").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertDailyActivity(
        userId: String,
        dateKey: String,
        steps: Long,
        walkingKm: Double,
        runningKm: Double,
        activeMinutes: Long,
        caloriesBurned: Long,
        sourceType: ActivitySourceType
    ): Result<Unit> {
        val path = "users/$userId/activityLogs/$dateKey"
        return try {
            val uid = requireUserId(userId)
            val validDateKey = requireValidDateKey(dateKey)
            val docRef = userDoc(uid).collection("activityLogs").document(validDateKey)
            val existing = docRef.get().await()
            val boundedSteps = steps.coerceIn(0L, 200000L)
            val boundedWalk = walkingKm.coerceIn(0.0, 300.0)
            val boundedRun = runningKm.coerceIn(0.0, 300.0)
            val boundedMins = activeMinutes.coerceIn(0L, 1440L)
            val boundedCals = caloriesBurned.coerceIn(0L, 15000L)

            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "steps" to boundedSteps,
                        "walkingKm" to boundedWalk,
                        "runningKm" to boundedRun,
                        "activeMinutes" to boundedMins,
                        "caloriesBurned" to boundedCals,
                        "sourceType" to sourceType.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "steps" to boundedSteps,
                        "walkingKm" to boundedWalk,
                        "runningKm" to boundedRun,
                        "activeMinutes" to boundedMins,
                        "caloriesBurned" to boundedCals,
                        "sourceType" to sourceType.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addNotification(
        userId: String,
        title: String,
        message: String,
        category: NotificationCategory
    ): Result<Unit> {
        var docPath = "users/$userId/notifications"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("notifications").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(100),
                    "message" to message.trim().take(300),
                    "category" to category.name,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDailyActivity(userId: String, dateKey: String): Result<Unit> {
        val path = "users/$userId/activityLogs/$dateKey"
        return try {
            val uid = requireUserId(userId)
            val safeId = requireValidDocId(dateKey, "activity date ID")
            userDoc(uid).collection("activityLogs").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(userId: String, notificationId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notificationId"
        return try {
            val uid = requireUserId(userId)
            val safeId = requireValidDocId(notificationId, "notification ID")
            userDoc(uid).collection("notifications").document(safeId).update(
                mapOf(
                    "readFlag" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(userId: String, notificationId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notificationId"
        return try {
            val uid = requireUserId(userId)
            val safeId = requireValidDocId(notificationId, "notification ID")
            userDoc(uid).collection("notifications").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun isoFormatTimestamp(ts: com.google.firebase.Timestamp): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(ts.toDate())
    }

    private fun toJsonSafe(value: Any?): Any {
        return when (value) {
            null -> JSONObject.NULL
            is com.google.firebase.Timestamp -> isoFormatTimestamp(value)
            is Map<*, *> -> JSONObject().apply {
                value.forEach { (k, v) ->
                    if (k is String) put(k, toJsonSafe(v))
                }
            }
            is List<*> -> JSONArray().apply {
                value.forEach { put(toJsonSafe(it)) }
            }
            else -> value
        }
    }

    suspend fun exportUserDataJson(userId: String): Result<String> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val root = JSONObject()
            val profileSnap = userDoc(uid).get().await()
            root.put("profile", toJsonSafe(profileSnap.data ?: emptyMap<String, Any>()))

            val subcollections = listOf(
                "workouts", "workoutTemplates", "nutritionLogs", "customFoods",
                "waterLogs", "sleepLogs", "bodyLogs", "activityLogs", "notifications"
            )
            for (sub in subcollections) {
                val snap = userDoc(uid).collection(sub).get().await()
                val arr = JSONArray()
                snap.documents.forEach { doc ->
                    val obj = toJsonSafe(doc.data ?: emptyMap<String, Any>()) as JSONObject
                    obj.put("documentId", doc.id)
                    arr.put(obj)
                }
                root.put(sub, arr)
            }
            Result.success(root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val subcollections = listOf(
                "workouts", "workoutTemplates", "nutritionLogs", "customFoods",
                "waterLogs", "sleepLogs", "bodyLogs", "activityLogs", "notifications"
            )
            for (sub in subcollections) {
                val snap = userDoc(uid).collection(sub).get().await()
                if (!snap.isEmpty) {
                    snap.documents.chunked(400).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                }
            }
            userDoc(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
