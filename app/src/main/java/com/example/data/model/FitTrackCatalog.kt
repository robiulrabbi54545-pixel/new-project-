package com.example.data.model

data class ExerciseCatalogItem(
    val id: String,
    val name: String,
    val category: WorkoutCategory,
    val muscleGroup: String,
    val equipment: String,
    val difficulty: String,
    val instructions: List<String>,
    val defaultSets: Int = 3,
    val defaultReps: Int = 10,
    val defaultWeightKg: Double = 20.0,
    val metValue: Double = 5.5
)

data class ProgramPreset(
    val id: String,
    val name: String,
    val category: WorkoutCategory,
    val difficulty: String,
    val estimatedMinutes: Int,
    val description: String,
    val exercises: List<ExerciseEntry>
)

data class ReferenceFoodItem(
    val id: String,
    val name: String,
    val servingLabel: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val sourceType: NutritionSourceType
)

object FitTrackCatalog {
    val exercises: List<ExerciseCatalogItem> = listOf(
        ExerciseCatalogItem(
            id = "ex_bench_press",
            name = "Barbell Bench Press",
            category = WorkoutCategory.STRENGTH,
            muscleGroup = "Chest",
            equipment = "Barbell, Bench",
            difficulty = "INTERMEDIATE",
            instructions = listOf(
                "Set your eyes directly beneath the bar and plant feet firmly on the floor.",
                "Retract shoulder blades, grip slightly wider than shoulder width.",
                "Lower the bar under control to mid-chest, then drive up evenly."
            ),
            defaultSets = 4, defaultReps = 8, defaultWeightKg = 60.0, metValue = 6.0
        ),
        ExerciseCatalogItem(
            id = "ex_back_squat",
            name = "Barbell Back Squat",
            category = WorkoutCategory.STRENGTH,
            muscleGroup = "Legs",
            equipment = "Barbell, Rack",
            difficulty = "INTERMEDIATE",
            instructions = listOf(
                "Rest barbell across upper traps, brace core before unracking.",
                "Sit hips back and bend knees until thighs reach parallel.",
                "Drive through mid-foot to stand tall while keeping chest proud."
            ),
            defaultSets = 4, defaultReps = 8, defaultWeightKg = 80.0, metValue = 6.5
        ),
        ExerciseCatalogItem(
            id = "ex_deadlift",
            name = "Conventional Deadlift",
            category = WorkoutCategory.STRENGTH,
            muscleGroup = "Posterior Chain",
            equipment = "Barbell",
            difficulty = "ADVANCED",
            instructions = listOf(
                "Stand with mid-foot under the bar, hinge hips back with flat spine.",
                "Engage lats and pull slack out of the bar before lifting.",
                "Push the floor away and lock hips through cleanly at the top."
            ),
            defaultSets = 3, defaultReps = 5, defaultWeightKg = 100.0, metValue = 7.0
        ),
        ExerciseCatalogItem(
            id = "ex_goblet_squat",
            name = "Dumbbell Goblet Squat",
            category = WorkoutCategory.HOME,
            muscleGroup = "Legs",
            equipment = "Dumbbell or Kettlebell",
            difficulty = "BEGINNER",
            instructions = listOf(
                "Hold a single dumbbell vertically against your sternum.",
                "Keep elbows tucked inside knees as you descend into a deep squat.",
                "Drive knees out and stand smoothly."
            ),
            defaultSets = 3, defaultReps = 12, defaultWeightKg = 16.0, metValue = 5.5
        ),
        ExerciseCatalogItem(
            id = "ex_db_row",
            name = "Single-Arm Dumbbell Row",
            category = WorkoutCategory.BODYBUILDING,
            muscleGroup = "Back",
            equipment = "Dumbbell, Bench",
            difficulty = "BEGINNER",
            instructions = listOf(
                "Support one knee and hand on a flat bench with neutral spine.",
                "Pull the dumbbell toward your hip, squeezing your shoulder blade.",
                "Lower with a 2-second eccentric stretch."
            ),
            defaultSets = 3, defaultReps = 12, defaultWeightKg = 18.0, metValue = 5.0
        ),
        ExerciseCatalogItem(
            id = "ex_ohp",
            name = "Overhead Dumbbell Press",
            category = WorkoutCategory.BODYBUILDING,
            muscleGroup = "Shoulders",
            equipment = "Dumbbells",
            difficulty = "BEGINNER",
            instructions = listOf(
                "Brace glutes and abs while holding dumbbells at shoulder height.",
                "Press overhead in a slight arc until biceps align near ears.",
                "Control the descent without arching your lower back."
            ),
            defaultSets = 3, defaultReps = 10, defaultWeightKg = 14.0, metValue = 5.0
        ),
        ExerciseCatalogItem(
            id = "ex_pushups",
            name = "Tempo Push-Ups",
            category = WorkoutCategory.HOME,
            muscleGroup = "Chest & Core",
            equipment = "Bodyweight",
            difficulty = "BEGINNER",
            instructions = listOf(
                "Keep hands under shoulders and body in a rigid plank line.",
                "Lower chest to an inch above the floor over 3 seconds.",
                "Press explosively back to full lockout."
            ),
            defaultSets = 3, defaultReps = 15, defaultWeightKg = 0.0, metValue = 5.5
        ),
        ExerciseCatalogItem(
            id = "ex_kb_swing",
            name = "Kettlebell Swings",
            category = WorkoutCategory.HIIT,
            muscleGroup = "Full Body",
            equipment = "Kettlebell",
            difficulty = "INTERMEDIATE",
            instructions = listOf(
                "Hike the kettlebell between thighs with a sharp hip hinge.",
                "Snap hips forward explosively to float the bell to chest height.",
                "Keep arms relaxed and spine neutral throughout."
            ),
            defaultSets = 4, defaultReps = 20, defaultWeightKg = 16.0, metValue = 8.5
        ),
        ExerciseCatalogItem(
            id = "ex_burpees",
            name = "Burpee Intervals",
            category = WorkoutCategory.HIIT,
            muscleGroup = "Conditioning",
            equipment = "Bodyweight",
            difficulty = "INTERMEDIATE",
            instructions = listOf(
                "Squat down, plant hands, and jump feet back to a crisp plank.",
                "Drop chest to floor or hold plank, snap feet forward, and jump vertically.",
                "Maintain steady rhythmic breathing."
            ),
            defaultSets = 4, defaultReps = 12, defaultWeightKg = 0.0, metValue = 9.0
        ),
        ExerciseCatalogItem(
            id = "ex_zone2_run",
            name = "Zone 2 Endurance Run",
            category = WorkoutCategory.RUNNING,
            muscleGroup = "Cardiovascular",
            equipment = "Running Shoes",
            difficulty = "BEGINNER",
            instructions = listOf(
                "Run at an aerobic conversational pace (65–75% max heart rate).",
                "Keep cadence quick and light (170+ steps/min).",
                "Focus on relaxed shoulders and tall posture."
            ),
            defaultSets = 1, defaultReps = 30, defaultWeightKg = 0.0, metValue = 9.5
        ),
        ExerciseCatalogItem(
            id = "ex_cycling_intervals",
            name = "Cycling Power Intervals",
            category = WorkoutCategory.CYCLING,
            muscleGroup = "Legs & Cardio",
            equipment = "Road or Stationary Bike",
            difficulty = "INTERMEDIATE",
            instructions = listOf(
                "Warm up 5 minutes at high cadence and light resistance.",
                "Alternate 60s high-wattage pushes with 60s easy spin recovery.",
                "Finish with 5 minutes smooth cool-down."
            ),
            defaultSets = 6, defaultReps = 1, defaultWeightKg = 0.0, metValue = 8.5
        ),
        ExerciseCatalogItem(
            id = "ex_vinyasa_flow",
            name = "Athletic Vinyasa Flow",
            category = WorkoutCategory.YOGA,
            muscleGroup = "Full Body Mobility",
            equipment = "Yoga Mat",
            difficulty = "BEGINNER",
            instructions = listOf(
                "Synchronize slow nasal inhales and exhales with sun salutations.",
                "Hold Warrior II and Crescent Lunge for 5 deep breaths per side.",
                "Finish in supine twist and 2-minute box breathing."
            ),
            defaultSets = 1, defaultReps = 20, defaultWeightKg = 0.0, metValue = 3.2
        ),
        ExerciseCatalogItem(
            id = "ex_hip_mobility",
            name = "90/90 Hip & Thoracic Flow",
            category = WorkoutCategory.MOBILITY,
            muscleGroup = "Hips & Spine",
            equipment = "Mat",
            difficulty = "BEGINNER",
            instructions = listOf(
                "Sit in 90/90 shin box position and rotate knees cleanly side to side.",
                "Perform thoracic open-books on each side for 8 slow reps.",
                "Hold deep squat pry for 45 seconds."
            ),
            defaultSets = 2, defaultReps = 10, defaultWeightKg = 0.0, metValue = 2.8
        ),
        ExerciseCatalogItem(
            id = "ex_swim_laps",
            name = "Freestyle Swim Laps",
            category = WorkoutCategory.SWIMMING,
            muscleGroup = "Full Body",
            equipment = "Pool, Goggles",
            difficulty = "INTERMEDIATE",
            instructions = listOf(
                "Maintain streamlined horizontal body position and bilateral breathing.",
                "Swim 4x100m steady pace with 20s wall rest.",
                "Keep kick compact from the hips."
            ),
            defaultSets = 4, defaultReps = 4, defaultWeightKg = 0.0, metValue = 8.0
        )
    )

    val programs: List<ProgramPreset> = listOf(
        ProgramPreset(
            id = "prog_beginner_fullbody",
            name = "Beginner Full-Body Foundations",
            category = WorkoutCategory.HOME,
            difficulty = "BEGINNER",
            estimatedMinutes = 35,
            description = "Build confidence, joint stability, and core strength with accessible movements.",
            exercises = listOf(
                ExerciseEntry("Dumbbell Goblet Squat", "Legs", 3, 12, 14.0),
                ExerciseEntry("Tempo Push-Ups", "Chest & Core", 3, 12, 0.0),
                ExerciseEntry("Single-Arm Dumbbell Row", "Back", 3, 12, 14.0),
                ExerciseEntry("90/90 Hip & Thoracic Flow", "Hips & Spine", 2, 10, 0.0)
            )
        ),
        ProgramPreset(
            id = "prog_intermediate_upper",
            name = "Intermediate Upper Power",
            category = WorkoutCategory.STRENGTH,
            difficulty = "INTERMEDIATE",
            estimatedMinutes = 45,
            description = "Balanced push-pull strength block focused on progressive overload.",
            exercises = listOf(
                ExerciseEntry("Barbell Bench Press", "Chest", 4, 8, 60.0),
                ExerciseEntry("Single-Arm Dumbbell Row", "Back", 4, 10, 22.0),
                ExerciseEntry("Overhead Dumbbell Press", "Shoulders", 3, 10, 16.0),
                ExerciseEntry("Tempo Push-Ups", "Chest & Core", 3, 15, 0.0)
            )
        ),
        ProgramPreset(
            id = "prog_advanced_athletic",
            name = "Advanced Strength & HIIT",
            category = WorkoutCategory.STRENGTH,
            difficulty = "ADVANCED",
            estimatedMinutes = 55,
            description = "Heavy lower-body compound force paired with explosive conditioning.",
            exercises = listOf(
                ExerciseEntry("Barbell Back Squat", "Legs", 4, 6, 90.0),
                ExerciseEntry("Conventional Deadlift", "Posterior Chain", 3, 5, 110.0),
                ExerciseEntry("Kettlebell Swings", "Full Body", 4, 20, 20.0),
                ExerciseEntry("Burpee Intervals", "Conditioning", 4, 12, 0.0)
            )
        ),
        ProgramPreset(
            id = "prog_cardio_reset",
            name = "Zone 2 Run & Mobility Reset",
            category = WorkoutCategory.RUNNING,
            difficulty = "BEGINNER",
            estimatedMinutes = 35,
            description = "Aerobic base builder finished with restorative hip and spine mobility.",
            exercises = listOf(
                ExerciseEntry("Zone 2 Endurance Run", "Cardiovascular", 1, 25, 0.0),
                ExerciseEntry("Athletic Vinyasa Flow", "Full Body Mobility", 1, 10, 0.0)
            )
        )
    )

    val referenceFoods: List<ReferenceFoodItem> = listOf(
        ReferenceFoodItem("f_oats", "Rolled Oats & Whey Bowl", "1 bowl (280g)", 410, 32.0, 52.0, 7.5, 6.5, NutritionSourceType.DATABASE),
        ReferenceFoodItem("f_chicken_rice", "Grilled Chicken Breast & Jasmine Rice", "1 plate (350g)", 520, 46.0, 58.0, 9.0, 3.0, NutritionSourceType.DATABASE),
        ReferenceFoodItem("f_salmon_quinoa", "Baked Salmon, Quinoa & Greens", "1 bowl (340g)", 580, 40.0, 44.0, 24.0, 6.0, NutritionSourceType.DATABASE),
        ReferenceFoodItem("f_greek_yogurt", "Greek Yogurt 0% + Berries & Chia", "1 cup (220g)", 240, 22.0, 24.0, 4.5, 5.0, NutritionSourceType.DATABASE),
        ReferenceFoodItem("f_eggs_toast", "3 Whole Eggs & Sourdough Toast", "1 plate", 430, 24.0, 32.0, 21.0, 2.5, NutritionSourceType.DATABASE),
        ReferenceFoodItem("f_turkey_wrap", "Turkey Avocado Whole-Grain Wrap", "1 wrap", 460, 34.0, 38.0, 17.0, 7.0, NutritionSourceType.ESTIMATE),
        ReferenceFoodItem("f_protein_shake", "Whey Isolate & Banana Shake", "400 ml", 270, 28.0, 31.0, 2.5, 3.0, NutritionSourceType.DATABASE),
        ReferenceFoodItem("f_steak_potato", "Sirloin Steak & Sweet Potato", "1 plate (360g)", 610, 48.0, 46.0, 22.0, 5.5, NutritionSourceType.ESTIMATE),
        ReferenceFoodItem("f_almonds_apple", "Honeycrisp Apple & Raw Almonds", "1 snack pack", 260, 6.5, 29.0, 14.0, 7.0, NutritionSourceType.DATABASE),
        ReferenceFoodItem("f_tofu_stirfry", "Crispy Tofu & Broccoli Stir-Fry", "1 bowl (330g)", 440, 26.0, 48.0, 15.0, 8.0, NutritionSourceType.ESTIMATE),
        ReferenceFoodItem("f_cottage_cheese", "Low-Fat Cottage Cheese & Pineapple", "1 cup (200g)", 210, 24.0, 18.0, 4.0, 1.0, NutritionSourceType.DATABASE),
        ReferenceFoodItem("f_avocado_bowl", "Egg White, Avocado & Black Bean Bowl", "1 bowl", 390, 25.0, 36.0, 16.0, 10.0, NutritionSourceType.ESTIMATE)
    )
}
