package com.example.data.repository

import android.util.Log
import com.example.data.model.CoachChatMessage
import com.example.data.model.CoachMode
import com.example.data.model.ExerciseEntry
import com.example.data.model.FitnessGoal
import com.example.data.model.FitnessLevel
import com.example.data.model.GeneratedProgressAdvice
import com.example.data.model.GeneratedWorkoutPlan
import com.example.data.model.ProgressSuggestionItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiCoachRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiCoachRepository {

    private fun coachSystemInstruction(): Content = content {
        text(
            "You are FitTrack AI Coach, an evidence-based, supportive fitness and wellness specialist. " +
                "Adapt your tone and technical depth to the selected coaching mode (Beginner Coach, Strength Coach, " +
                "Weight Management Coach, Nutrition Assistant, or Advanced Training Coach). " +
                "Always personalize advice using the user's real metrics provided in context. " +
                "STRICT SAFETY RULES: Never provide medical diagnoses, prescribe medications, or recommend dangerous " +
                "extreme calorie deficits (<1200 kcal/day) or unsafe training practices. If the user asks about pain, " +
                "injury, medical conditions, or clinical nutrition, clearly state that they should consult a qualified " +
                "healthcare professional or registered dietitian."
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = coachSystemInstruction()
        )

    private val primaryChatModel by lazy {
        createChatModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val workoutPlanSchema = Schema.obj(
        properties = mapOf(
            "planTitle" to Schema.string(description = "Descriptive title for the workout plan"),
            "targetLevel" to Schema.string(description = "BEGINNER, INTERMEDIATE, or ADVANCED"),
            "focusSummary" to Schema.string(description = "1-2 sentence explanation of how the session fits the user's goal"),
            "exercises" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Exercise name"),
                        "muscleGroup" to Schema.string(description = "Primary muscle group or system"),
                        "sets" to Schema.integer(description = "Number of sets"),
                        "reps" to Schema.integer(description = "Reps per set (or minutes for cardio)"),
                        "weightKg" to Schema.double(description = "Suggested load in kg, 0 for bodyweight")
                    )
                ),
                description = "4 to 6 exercises ordered logically from compound to accessory/cooldown"
            ),
            "safetyNote" to Schema.string(description = "Brief form cue and safety reminder")
        )
    )

    private fun planConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = workoutPlanSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = planConfig(ThinkingLevel.LOW),
            systemInstruction = coachSystemInstruction()
        )
    }

    private val fallbackPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = planConfig(ThinkingLevel.MINIMAL),
            systemInstruction = coachSystemInstruction()
        )
    }

    private val progressAdviceSchema = Schema.obj(
        properties = mapOf(
            "readinessTitle" to Schema.string(description = "Short encouraging readiness headline (3-6 words)"),
            "fitnessLevelAdaptedNote" to Schema.string(description = "1-2 sentences explaining how guidance adapts to the user's fitness level and goal"),
            "suggestions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "area" to Schema.string(description = "Training, Recovery, Nutrition, or Consistency"),
                        "headline" to Schema.string(description = "Short actionable title"),
                        "actionStep" to Schema.string(description = "Specific concrete action for the next 3-7 days"),
                        "rationale" to Schema.string(description = "Why this fits their logged FitTrack numbers")
                    )
                ),
                description = "3 to 4 personalized progress suggestions covering training, recovery, and nutrition"
            ),
            "nextWeekTarget" to Schema.string(description = "Single measurable 7-day target based on current activity and workout metrics")
        )
    )

    private fun adviceConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = progressAdviceSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryAdviceModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = adviceConfig(ThinkingLevel.LOW),
            systemInstruction = coachSystemInstruction()
        )
    }

    private val fallbackAdviceModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = adviceConfig(ThinkingLevel.MINIMAL),
            systemInstruction = coachSystemInstruction()
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamCoachReply(
        mode: CoachMode,
        userContextSummary: String,
        priorHistory: List<CoachChatMessage>,
        userPrompt: String,
        onPartialText: (String) -> Unit
    ): String {
        val chatHistory = buildList {
            add(content("user") { text("Current User Context:\n$userContextSummary\nSelected Mode: ${mode.label} (${mode.tagline})") })
            add(content("model") { text("Understood. I will coach in ${mode.label} mode using your live FitTrack metrics.") })
            priorHistory.takeLast(8).forEach { msg ->
                add(content(if (msg.isFromUser) "user" else "model") { text(msg.text) })
            }
        }

        val fullPrompt = "[Mode: ${mode.label}] $userPrompt"
        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun generateStructuredWorkoutPlan(
        mode: CoachMode,
        fitnessLevel: FitnessLevel,
        userContextSummary: String,
        focusRequest: String
    ): GeneratedWorkoutPlan {
        val levelProgrammingRule = when (fitnessLevel) {
            FitnessLevel.BEGINNER -> "BEGINNER rules: 4 foundational exercises, 2-3 sets, moderate reps (10-15), prioritize form, stability, and manageable loads."
            FitnessLevel.INTERMEDIATE -> "INTERMEDIATE rules: 4-5 compound + accessory exercises, 3-4 sets, progressive overload rep ranges (8-12)."
            FitnessLevel.ADVANCED -> "ADVANCED rules: 5-6 exercises with primary heavy compounds (4 sets, 5-8 reps) + targeted hypertrophy accessories (3 sets, 10-15 reps)."
            FitnessLevel.PROFESSIONAL -> "PROFESSIONAL rules: 5-6 high-performance athletic exercises with strength/power pairing, 4-5 sets on primaries, crisp progression cues."
        }
        val prompt = """
            Mode: ${mode.label}
            User Fitness Level: ${fitnessLevel.label} (${fitnessLevel.subtitle})
            Programming Guidance: $levelProgrammingRule
            User Metrics & History:
            $userContextSummary

            Request: Generate a safe, actionable workout session tailored to this user for: $focusRequest.
            Use realistic sets, reps, and weights (0 for bodyweight). Set targetLevel to ${fitnessLevel.name}.
        """.trimIndent()

        val jsonString = runWithFallback(primaryPlanModel, fallbackPlanModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        check(jsonString.isNotBlank()) { "AI model returned an empty workout plan." }
        val json = JSONObject(jsonString)
        val exercisesArr = json.getJSONArray("exercises")
        val exercises = buildList {
            for (i in 0 until exercisesArr.length()) {
                val item = exercisesArr.getJSONObject(i)
                add(
                    ExerciseEntry(
                        name = item.optString("name", "Exercise ${i + 1}"),
                        muscleGroup = item.optString("muscleGroup", "Full Body"),
                        sets = item.optInt("sets", 3).toLong().coerceIn(1L, 20L),
                        reps = item.optInt("reps", 10).toLong().coerceIn(1L, 100L),
                        weightKg = item.optDouble("weightKg", 0.0).coerceIn(0.0, 500.0)
                    )
                )
            }
        }
        return GeneratedWorkoutPlan(
            planTitle = json.optString("planTitle", "Custom AI Plan"),
            targetLevel = json.optString("targetLevel", fitnessLevel.name),
            focusSummary = json.optString("focusSummary", "Tailored session based on your goals."),
            exercises = exercises,
            safetyNote = json.optString("safetyNote", "Warm up 5 minutes and stop if you feel sharp pain.")
        )
    }

    suspend fun generateProgressSuggestions(
        mode: CoachMode,
        fitnessLevel: FitnessLevel,
        fitnessGoal: FitnessGoal,
        userContextSummary: String
    ): GeneratedProgressAdvice {
        val prompt = """
            Coaching Mode: ${mode.label}
            User Fitness Level: ${fitnessLevel.label} (${fitnessLevel.subtitle})
            Primary Goal: ${fitnessGoal.label}
            Live User Telemetry & History:
            $userContextSummary

            Analyze the user's recent workouts, daily steps, calorie/protein intake, sleep average, and weight trend.
            Provide level-appropriate progress suggestions (e.g., habit consistency for beginners, progressive overload & protein timing for intermediate, volume/deload & recovery optimization for advanced/pro).
            Keep recommendations safe, practical, and non-medical.
        """.trimIndent()

        val jsonString = runWithFallback(primaryAdviceModel, fallbackAdviceModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        check(jsonString.isNotBlank()) { "AI model returned empty progress suggestions." }
        val json = JSONObject(jsonString)
        val arr = json.optJSONArray("suggestions")
        val items = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        ProgressSuggestionItem(
                            area = obj.optString("area", "Training"),
                            headline = obj.optString("headline", "Stay Consistent"),
                            actionStep = obj.optString("actionStep", "Complete your next scheduled session."),
                            rationale = obj.optString("rationale", "Supports steady weekly momentum.")
                        )
                    )
                }
            }
        }
        return GeneratedProgressAdvice(
            readinessTitle = json.optString("readinessTitle", "Ready to Progress"),
            fitnessLevelAdaptedNote = json.optString(
                "fitnessLevelAdaptedNote",
                "Calibrated for ${fitnessLevel.label} training with a focus on ${fitnessGoal.label}."
            ),
            suggestions = items,
            nextWeekTarget = json.optString("nextWeekTarget", "Hit your weekly workout and step targets.")
        )
    }
}
