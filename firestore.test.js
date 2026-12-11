const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any FitTrack documents", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      fitnessLevel: "BEGINNER",
      activityLevel: "MODERATE",
      fitnessGoal: "STAY_HEALTHY",
      unitSystem: "METRIC",
      onboardingCompleted: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("workouts").get()
  );
});

test("Owner can create and partially update UserProfile; cross-user and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Runner",
      email: "alice@example.com",
      age: 29,
      heightCm: 168.0,
      currentWeightKg: 64.5,
      startingWeightKg: 66.0,
      targetWeightKg: 60.0,
      fitnessLevel: "INTERMEDIATE",
      activityLevel: "ACTIVE",
      fitnessGoal: "IMPROVE_ENDURANCE",
      preferredWorkoutType: "Running",
      availableEquipment: "Dumbbells, Mat",
      workoutDaysPerWeek: 4,
      dailyStepGoal: 10000,
      dailyCalorieGoal: 2100,
      dailyBurnGoal: 500,
      dailyWaterGoalMl: 2500,
      dailySleepGoalHours: 8.0,
      dailyProteinGoalG: 130,
      dailyCarbsGoalG: 220,
      dailyFatGoalG: 65,
      weeklyWorkoutGoal: 4,
      monthlyWorkoutGoal: 16,
      unitSystem: "METRIC",
      workoutRemindersEnabled: true,
      hydrationRemindersEnabled: true,
      goalRemindersEnabled: true,
      onboardingCompleted: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      currentWeightKg: 63.8,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt change fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read/write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Workouts and templates: owner CRUD succeeds, @DocumentId id key fails, cross-user fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("w_1").set({
      userId: ALICE_UID,
      title: "Upper Body Strength",
      category: "STRENGTH",
      dateKey: "2026-12-11",
      durationSeconds: 2700,
      caloriesBurned: 360,
      totalVolumeKg: 4200.0,
      distanceKm: 0.0,
      exerciseCount: 2,
      totalSets: 6,
      exercises: [
        { name: "Bench Press", muscleGroup: "Chest", sets: 3, reps: 10, weightKg: 60.0 },
        { name: "Barbell Row", muscleGroup: "Back", sets: 3, reps: 10, weightKg: 50.0 },
      ],
      notes: "Felt strong",
      savedAsTemplate: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update on notes
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("w_1").update({
      notes: "New PR on Bench",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId `id` inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("w_2").set({
      id: "w_2",
      userId: ALICE_UID,
      title: "Invalid ID Field",
      category: "CARDIO",
      dateKey: "2026-12-11",
      durationSeconds: 900,
      caloriesBurned: 120,
      exercises: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // List own workouts succeeds; cross-user list fails
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("workouts").get()
  );

  // Workout template create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutTemplates").doc("tpl_1").set({
      userId: ALICE_UID,
      name: "Push Day A",
      category: "BODYBUILDING",
      difficulty: "INTERMEDIATE",
      estimatedMinutes: 45,
      exercises: [{ name: "Incline Press", muscleGroup: "Chest", sets: 4, reps: 8, weightKg: 50.0 }],
      createdAt: now,
    })
  );
});

test("Nutrition, water, sleep, body, activity, and notification collections enforce owner & bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Nutrition
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("nutritionLogs").doc("n_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-11",
      mealType: "BREAKFAST",
      foodName: "Oats & Whey",
      servingLabel: "1 bowl",
      servings: 1.0,
      calories: 420,
      proteinG: 32.0,
      carbsG: 54.0,
      fatG: 8.0,
      fiberG: 7.0,
      sourceType: "DATABASE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Custom Food
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customFoods").doc("cf_1").set({
      userId: ALICE_UID,
      name: "Homemade Shake",
      servingLabel: "400 ml",
      calories: 380,
      proteinG: 35.0,
      carbsG: 40.0,
      fatG: 7.0,
      fiberG: 4.0,
      createdAt: now,
    })
  );

  // Water
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("waterLogs").doc("wat_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-11",
      amountMl: 500,
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("waterLogs").doc("wat_bad").set({
      userId: ALICE_UID,
      dateKey: "2026-12-11",
      amountMl: 99999,
      createdAt: now,
    })
  );

  // Sleep
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sleepLogs").doc("sl_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-11",
      bedtimeLabel: "22:45",
      wakeTimeLabel: "06:30",
      durationHours: 7.75,
      qualityRating: 4,
      sourceType: "MANUAL",
      notes: "Deep rest",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Body metric
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bodyLogs").doc("bm_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-11",
      weightKg: 64.2,
      waistCm: 74.0,
      createdAt: now,
    })
  );

  // Daily Activity
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activityLogs").doc("2026-12-11").set({
      userId: ALICE_UID,
      dateKey: "2026-12-11",
      steps: 8420,
      walkingKm: 6.1,
      runningKm: 0.0,
      activeMinutes: 52,
      caloriesBurned: 340,
      sourceType: "DEVICE_SENSOR",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Notification
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      userId: ALICE_UID,
      title: "First Workout",
      message: "You logged your first FitTrack session!",
      category: "ACHIEVEMENT",
      readFlag: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").update({
      readFlag: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user isolation on subcollections
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("nutritionLogs").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bodyLogs").get()
  );
});
