package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.PreferencesManager
import com.example.core.StepSensorManager
import com.example.core.ThemeMode
import com.example.core.configureAppCheck
import com.example.data.model.ExerciseEntry
import com.example.data.model.FitnessGoal
import com.example.data.model.FitnessLevel
import com.example.data.model.WorkoutCategory
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.FitTrackRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.FitCard
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.NutritionScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.WorkoutScreen
import com.example.ui.theme.FitTrackTheme
import com.example.ui.viewmodel.FitTrackDataBundle
import com.example.ui.viewmodel.FitTrackViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

object FitRoute {
    const val HOME = "home"
    const val ACTIVITY = "activity"
    const val WORKOUT = "workout"
    const val NUTRITION = "nutrition"
    const val PROGRESS = "progress"
    const val COACH = "coach"
    const val PROFILE = "profile"
}

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val primaryBottomDestinations = listOf(
    NavDestinationItem(FitRoute.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    NavDestinationItem(FitRoute.WORKOUT, "Workout", Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter),
    NavDestinationItem(FitRoute.NUTRITION, "Nutrition", Icons.Filled.Restaurant, Icons.Outlined.Restaurant),
    NavDestinationItem(FitRoute.PROGRESS, "Progress", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    NavDestinationItem(FitRoute.COACH, "Coach", Icons.Filled.AutoAwesome, Icons.Filled.AutoAwesome)
)

private val railDestinations = listOf(
    NavDestinationItem(FitRoute.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    NavDestinationItem(FitRoute.ACTIVITY, "Activity", Icons.Filled.DirectionsWalk, Icons.Outlined.DirectionsWalk),
    NavDestinationItem(FitRoute.WORKOUT, "Workout", Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter),
    NavDestinationItem(FitRoute.NUTRITION, "Nutrition", Icons.Filled.Restaurant, Icons.Outlined.Restaurant),
    NavDestinationItem(FitRoute.PROGRESS, "Progress", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    NavDestinationItem(FitRoute.COACH, "AI Coach", Icons.Filled.AutoAwesome, Icons.Filled.AutoAwesome),
    NavDestinationItem(FitRoute.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val preferencesManager = remember { PreferencesManager(applicationContext) }
            val themeMode by preferencesManager.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.DARK)

            FitTrackTheme(themeMode = themeMode) {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedFitTrackRoot(
                currentUserId = user.uid,
                displayName = user.displayName,
                email = user.email,
                photoUrl = user.photoUrl?.toString()
            )
        }
    }
}

@Composable
private fun AuthenticatedFitTrackRoot(
    currentUserId: String,
    displayName: String?,
    email: String?,
    photoUrl: String?
) {
    val viewModel: FitTrackViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FitTrackViewModel(
                    repository = FitTrackRepository(db),
                    aiCoachRepository = AiCoachRepository(),
                    preferencesManager = PreferencesManager(app),
                    stepSensorManager = StepSensorManager(app),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialEmail = email,
                    initialPhotoUrl = photoUrl
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val activeWorkout by viewModel.activeWorkout.collectAsStateWithLifecycle()
    val sensorState by viewModel.sensorState.collectAsStateWithLifecycle()
    val coachMode by viewModel.coachMode.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val aiChatState by viewModel.aiChatState.collectAsStateWithLifecycle()
    val aiPlanState by viewModel.aiPlanState.collectAsStateWithLifecycle()
    val aiAdviceState by viewModel.aiAdviceState.collectAsStateWithLifecycle()
    val healthConnectPreferred by viewModel.healthConnectPreferred.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val exportedJson by viewModel.exportedJson.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshStepSensorOnResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    when (val state = uiState) {
        UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Syncing FitTrack...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        is UiState.Error -> {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) { CredentialManager.create(context) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                FitCard {
                    Text("Unable to load FitTrack", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(state.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.height(12.dp))
                    androidx.compose.material3.Button(onClick = { signOutUser(credentialManager, scope) }) {
                        Text("Sign Out")
                    }
                }
            }
        }
        is UiState.Success -> {
            val bundle = state.data
            if (bundle.profile != null && !bundle.profile.onboardingCompleted) {
                OnboardingScreen(
                    existingProfile = bundle.profile,
                    onComplete = { name, age, heightCm, weightKg, targetKg, fitLvl, actLvl, goal, prefType, equip, days, unit ->
                        viewModel.completeOnboarding(name, age, heightCm, weightKg, targetKg, fitLvl, actLvl, goal, prefType, equip, days, unit)
                    },
                    onSkip = { viewModel.skipOnboarding() }
                )
            } else {
                FitTrackMainShell(
                    bundle = bundle,
                    viewModel = viewModel,
                    themeMode = themeMode,
                    activeWorkout = activeWorkout,
                    sensorState = sensorState,
                    coachMode = coachMode,
                    chatMessages = chatMessages,
                    aiChatState = aiChatState,
                    aiPlanState = aiPlanState,
                    aiAdviceState = aiAdviceState,
                    healthConnectPreferred = healthConnectPreferred,
                    actionMessage = actionMessage,
                    exportedJson = exportedJson
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FitTrackMainShell(
    bundle: FitTrackDataBundle,
    viewModel: FitTrackViewModel,
    themeMode: ThemeMode,
    activeWorkout: com.example.ui.viewmodel.ActiveWorkoutSession?,
    sensorState: com.example.core.StepSensorState,
    coachMode: com.example.data.model.CoachMode,
    chatMessages: List<com.example.data.model.CoachChatMessage>,
    aiChatState: com.example.ui.viewmodel.AiChatUiState,
    aiPlanState: com.example.ui.viewmodel.AiPlanUiState,
    aiAdviceState: com.example.ui.viewmodel.AiAdviceUiState,
    healthConnectPreferred: Boolean,
    actionMessage: String?,
    exportedJson: String?
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: FitRoute.HOME

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(actionMessage) {
        if (!actionMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(actionMessage)
            viewModel.clearActionMessage()
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isWideScreen) {
                NavigationRail(
                    modifier = Modifier.windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
                    ),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    railDestinations.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label) }
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        ),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = when (currentRoute) {
                                        FitRoute.HOME -> "FITTRACK"
                                        FitRoute.ACTIVITY -> "Activity & Recovery"
                                        FitRoute.WORKOUT -> "Workouts"
                                        FitRoute.NUTRITION -> "Nutrition"
                                        FitRoute.PROGRESS -> "Progress & Goals"
                                        FitRoute.COACH -> "AI Coach"
                                        FitRoute.PROFILE -> "Profile & Settings"
                                        else -> "FITTRACK"
                                    },
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                if (activeWorkout != null && currentRoute != FitRoute.WORKOUT) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.clickable { navigateTopLevel(FitRoute.WORKOUT) }
                                    ) {
                                        Text(
                                            text = "LIVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        },
                        actions = {
                            if (!isWideScreen) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (currentRoute == FitRoute.ACTIVITY) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { navigateTopLevel(FitRoute.ACTIVITY) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                                            contentDescription = "Activity, Water & Sleep",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${bundle.todaySteps}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                                IconButton(onClick = { navigateTopLevel(FitRoute.PROFILE) }) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Person,
                                            contentDescription = "Profile & Notifications",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!isWideScreen) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            primaryBottomDestinations.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = FitRoute.HOME,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    composable(FitRoute.HOME) {
                        DashboardScreen(
                            bundle = bundle,
                            onStartWorkoutClick = {
                                if (activeWorkout == null) {
                                    viewModel.startWorkoutSession(
                                        title = "Quick Full-Body Session",
                                        category = WorkoutCategory.STRENGTH,
                                        exercises = listOf(
                                            ExerciseEntry("Dumbbell Goblet Squat", "Legs", 3, 12, 16.0),
                                            ExerciseEntry("Tempo Push-Ups", "Chest & Core", 3, 12, 0.0)
                                        )
                                    )
                                }
                                navigateTopLevel(FitRoute.WORKOUT)
                            },
                            onQuickAddWater = { ml -> viewModel.addWater(ml) },
                            onNavigateToActivity = { navigateTopLevel(FitRoute.ACTIVITY) },
                            onNavigateToWorkout = { navigateTopLevel(FitRoute.WORKOUT) },
                            onNavigateToNutrition = { navigateTopLevel(FitRoute.NUTRITION) },
                            onNavigateToProgress = { navigateTopLevel(FitRoute.PROGRESS) },
                            onNavigateToCoach = { navigateTopLevel(FitRoute.COACH) },
                            onOpenNotifications = { navigateTopLevel(FitRoute.PROFILE) }
                        )
                    }

                    composable(FitRoute.ACTIVITY) {
                        ActivityScreen(
                            bundle = bundle,
                            sensorState = sensorState,
                            onSensorPermissionGranted = { viewModel.startStepSensorIfPermitted() },
                            onLogManualActivity = { s, wKm, rKm, mins, cals ->
                                viewModel.logManualActivity(s, wKm, rKm, mins, cals)
                            },
                            onDeleteActivity = { dateKey -> viewModel.deleteActivityRecord(dateKey) },
                            onAddWater = { ml -> viewModel.addWater(ml) },
                            onDeleteWater = { id -> viewModel.deleteWaterLog(id) },
                            onUpdateWaterGoal = { ml ->
                                viewModel.updateProfileAndGoals(mapOf("dailyWaterGoalMl" to ml.toLong()))
                            },
                            onAddSleep = { bed, wake, dur, quality, notes ->
                                viewModel.addSleep(bed, wake, dur, quality, notes)
                            },
                            onDeleteSleep = { id -> viewModel.deleteSleepLog(id) },
                            onUpdateSleepGoal = { hrs ->
                                viewModel.updateProfileAndGoals(mapOf("dailySleepGoalHours" to hrs))
                            }
                        )
                    }

                    composable(FitRoute.WORKOUT) {
                        WorkoutScreen(
                            bundle = bundle,
                            activeWorkout = activeWorkout,
                            onStartSession = { title, cat, exs -> viewModel.startWorkoutSession(title, cat, exs) },
                            onTogglePause = { viewModel.toggleWorkoutPause() },
                            onStartRestTimer = { sec -> viewModel.startRestTimer(sec) },
                            onCancelRestTimer = { viewModel.cancelRestTimer() },
                            onUpdateActiveExercises = { exs -> viewModel.updateActiveExercises(exs) },
                            onUpdateActiveNotesAndDistance = { n, d -> viewModel.updateActiveNotesAndDistance(n, d) },
                            onFinishActiveWorkout = { saveTpl -> viewModel.finishActiveWorkout(context, saveTpl) },
                            onDiscardActiveWorkout = { viewModel.discardActiveWorkout() },
                            onCreateTemplate = { name, cat, diff, mins, exs ->
                                viewModel.createWorkoutTemplate(name, cat, diff, mins, exs)
                            },
                            onDeleteTemplate = { id -> viewModel.deleteTemplate(id) },
                            onLogQuickWorkout = { title, cat, mins, cals, exs, distKm, notes ->
                                viewModel.logQuickWorkout(title, cat, mins, cals, exs, distKm, notes)
                            },
                            onDeleteWorkout = { id -> viewModel.deleteWorkout(id) }
                        )
                    }

                    composable(FitRoute.NUTRITION) {
                        NutritionScreen(
                            bundle = bundle,
                            onLogFood = { meal, name, srvLbl, srv, cals, p, c, f, fib, src ->
                                viewModel.logFood(meal, name, srvLbl, srv, cals, p, c, f, fib, src)
                            },
                            onSaveCustomFood = { name, srvLbl, cals, p, c, f, fib ->
                                viewModel.saveCustomFood(name, srvLbl, cals, p, c, f, fib)
                            },
                            onDeleteNutritionLog = { id -> viewModel.deleteNutritionLog(id) },
                            onUpdateNutritionGoals = { cal, p, c, f ->
                                viewModel.updateProfileAndGoals(
                                    mapOf(
                                        "dailyCalorieGoal" to cal.toLong(),
                                        "dailyProteinGoalG" to p.toLong(),
                                        "dailyCarbsGoalG" to c.toLong(),
                                        "dailyFatGoalG" to f.toLong()
                                    )
                                )
                            }
                        )
                    }

                    composable(FitRoute.PROGRESS) {
                        ProgressScreen(
                            bundle = bundle,
                            onLogBodyMetrics = { wKg, waist, chest, arms, bf, notes ->
                                viewModel.logBodyMetrics(wKg, waist, chest, arms, bf, notes)
                            },
                            onDeleteBodyMetric = { id -> viewModel.deleteBodyMetric(id) },
                            onToggleChallenge = { challengeId -> viewModel.toggleChallengeJoined(challengeId) },
                            onUpdateGoals = { steps, wk, mo, twKg ->
                                viewModel.updateProfileAndGoals(
                                    mapOf(
                                        "dailyStepGoal" to steps.toLong(),
                                        "weeklyWorkoutGoal" to wk.toLong(),
                                        "monthlyWorkoutGoal" to mo.toLong(),
                                        "targetWeightKg" to twKg
                                    )
                                )
                            }
                        )
                    }

                    composable(FitRoute.COACH) {
                        AiCoachScreen(
                            selectedMode = coachMode,
                            fitnessLevel = bundle.profile?.fitnessLevelEnum ?: FitnessLevel.BEGINNER,
                            fitnessGoal = bundle.profile?.fitnessGoalEnum ?: FitnessGoal.STAY_HEALTHY,
                            workoutDaysPerWeek = (bundle.profile?.workoutDaysPerWeek ?: 3L).toInt(),
                            messages = chatMessages,
                            chatState = aiChatState,
                            planState = aiPlanState,
                            adviceState = aiAdviceState,
                            onSelectMode = { viewModel.setCoachMode(it) },
                            onSendMessage = { viewModel.sendCoachMessage(it) },
                            onClearChat = { viewModel.clearChatHistory() },
                            onGeneratePlan = { viewModel.generateStructuredPlan(it) },
                            onGenerateProgressAdvice = { viewModel.generateProgressSuggestions() },
                            onStartGeneratedPlan = { title, cat, exs ->
                                viewModel.startWorkoutSession(title, cat, exs)
                                navigateTopLevel(FitRoute.WORKOUT)
                            },
                            onSavePlanTemplate = { viewModel.saveGeneratedPlanAsTemplate(it) }
                        )
                    }

                    composable(FitRoute.PROFILE) {
                        ProfileScreen(
                            bundle = bundle,
                            themeMode = themeMode,
                            sensorState = sensorState,
                            healthConnectPreferred = healthConnectPreferred,
                            exportedJson = exportedJson,
                            onThemeModeChange = { viewModel.setThemeMode(it) },
                            onToggleHealthConnectPreferred = { viewModel.setHealthConnectPreferred(it) },
                            onUpdateProfile = { updates -> viewModel.updateProfileAndGoals(updates) },
                            onMarkNotificationRead = { id -> viewModel.markNotificationRead(id) },
                            onDeleteNotification = { id -> viewModel.deleteNotification(id) },
                            onTriggerReminderCheck = { viewModel.triggerSampleReminderCheck(context) },
                            onExportData = { viewModel.exportUserData() },
                            onDismissExport = { viewModel.clearExportedJson() },
                            onSignOut = { signOutUser(credentialManager, scope) },
                            onDeleteAccount = {
                                viewModel.deleteAccountData {
                                    signOutUser(credentialManager, scope)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
