package io.github.philips148.wellnesscoach.ui.navigation

import android.net.Uri
import io.github.philips148.wellnesscoach.data.reminders.ReminderPreferencesRepository
import io.github.philips148.wellnesscoach.ui.reminders.ReminderPreferencesScreen
import io.github.philips148.wellnesscoach.ui.reminders.ReminderPreferencesViewModel
import io.github.philips148.wellnesscoach.ui.reminders.ReminderPreferencesViewModelFactory
import io.github.philips148.wellnesscoach.ui.auth.RegistrationScreen
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.philips148.wellnesscoach.data.auth.AuthRepository
import io.github.philips148.wellnesscoach.data.user.UserRepository
import io.github.philips148.wellnesscoach.ui.login.LoginScreen
import io.github.philips148.wellnesscoach.ui.login.LoginViewModel
import io.github.philips148.wellnesscoach.ui.login.LoginViewModelFactory
import io.github.philips148.wellnesscoach.ui.passwordreset.PasswordResetScreen
import io.github.philips148.wellnesscoach.ui.passwordreset.PasswordResetSentScreen
import io.github.philips148.wellnesscoach.ui.passwordreset.PasswordResetViewModel
import io.github.philips148.wellnesscoach.ui.passwordreset.PasswordResetViewModelFactory
import io.github.philips148.wellnesscoach.ui.profile.DeleteAccountScreen
import io.github.philips148.wellnesscoach.ui.profile.DeleteAccountViewModel
import io.github.philips148.wellnesscoach.ui.profile.DeleteAccountViewModelFactory
import io.github.philips148.wellnesscoach.ui.profile.ProfileScreen
import io.github.philips148.wellnesscoach.ui.profile.ProfileViewModel
import io.github.philips148.wellnesscoach.ui.profile.ProfileViewModelFactory
import io.github.philips148.wellnesscoach.ui.auth.RegistrationViewModel
import io.github.philips148.wellnesscoach.ui.auth.RegistrationViewModelFactory

import io.github.philips148.wellnesscoach.data.wellness.WellnessRepository
import io.github.philips148.wellnesscoach.ui.meals.MealTrackingScreen
import io.github.philips148.wellnesscoach.ui.meals.MealTrackingViewModel
import io.github.philips148.wellnesscoach.ui.meals.MealTrackingViewModelFactory

import io.github.philips148.wellnesscoach.data.hydration.WaterRepository
import io.github.philips148.wellnesscoach.ui.hydration.HydrationScreen
import io.github.philips148.wellnesscoach.ui.hydration.HydrationViewModel
import io.github.philips148.wellnesscoach.ui.hydration.HydrationViewModelFactory

import io.github.philips148.wellnesscoach.ui.workouts.WorkoutScreen
import io.github.philips148.wellnesscoach.ui.workouts.WorkoutViewModel
import io.github.philips148.wellnesscoach.ui.workouts.WorkoutViewModelFactory

import io.github.philips148.wellnesscoach.ui.checkins.CheckInScreen
import io.github.philips148.wellnesscoach.ui.checkins.CheckInViewModel
import io.github.philips148.wellnesscoach.ui.checkins.CheckInViewModelFactory
import io.github.philips148.wellnesscoach.ui.sleep.SleepScreen
import io.github.philips148.wellnesscoach.ui.sleep.SleepViewModel
import io.github.philips148.wellnesscoach.ui.sleep.SleepViewModelFactory

import io.github.philips148.wellnesscoach.ui.goals.GoalSettingsScreen
import io.github.philips148.wellnesscoach.ui.goals.GoalSettingsViewModel
import io.github.philips148.wellnesscoach.ui.goals.GoalSettingsViewModelFactory


import io.github.philips148.wellnesscoach.data.steps.PhoneStepDataSource
import io.github.philips148.wellnesscoach.data.steps.StepRepository
import io.github.philips148.wellnesscoach.ui.steps.StepRoute

import io.github.philips148.wellnesscoach.data.summary.SummaryRepository
import io.github.philips148.wellnesscoach.ui.dashboard.DashboardScreen
import io.github.philips148.wellnesscoach.ui.dashboard.DashboardViewModel
import io.github.philips148.wellnesscoach.ui.dashboard.DashboardViewModelFactory

import androidx.compose.material3.Scaffold
import androidx.navigation.compose.currentBackStackEntryAsState
import io.github.philips148.wellnesscoach.ui.logs.LogsScreen
import io.github.philips148.wellnesscoach.ui.progress.ProgressScreen
import io.github.philips148.wellnesscoach.ui.progress.ProgressViewModel
import io.github.philips148.wellnesscoach.ui.progress.ProgressViewModelFactory

import io.github.philips148.wellnesscoach.data.coach.CoachRepository
import io.github.philips148.wellnesscoach.ui.coach.CoachScreen
import io.github.philips148.wellnesscoach.ui.coach.CoachViewModel
import io.github.philips148.wellnesscoach.ui.coach.CoachViewModelFactory
@Composable
fun AppNavHost(
    userId: String?,
    authRepository: AuthRepository,
    userRepository: UserRepository,
    wellnessRepository: WellnessRepository,
    waterRepository: WaterRepository,
    stepRepository: StepRepository,
    phoneStepDataSource: PhoneStepDataSource,
    summaryRepository: SummaryRepository,
    coachRepository: CoachRepository,
    onSignOutClick: () -> Unit,
    reminderPreferencesRepository: ReminderPreferencesRepository,
    modifier: Modifier = Modifier,
    reminderRequest: Pair<String, String>? = null,
    onReminderConsumed: () -> Unit = {}
) {
    val registrationViewModel: RegistrationViewModel = viewModel(
        factory = RegistrationViewModelFactory(authRepository)
    )

    val registrationState = registrationViewModel.uiState

    var pendingSetupUserId by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    val handleRegistrationSuccess: () -> Unit = {
        if (registrationViewModel.uiState.registrationSuccessful) {
            val registeredUserId = authRepository.getCurrentUserId()

            if (registeredUserId != null) {
                pendingSetupUserId = registeredUserId
                registrationViewModel.resetForm()
            }
        }
    }

    // Remember setup before clearing the successful registration form.
    LaunchedEffect(userId, registrationState.registrationSuccessful) {
        if (registrationState.registrationSuccessful) {
            handleRegistrationSuccess()
        }
    }

    // Wait for profile storage and setup routing before signed-in navigation.
    val navigationUserId = if (
        registrationState.isLoading ||
        registrationState.isProfileSavePending ||
        (
                registrationState.registrationSuccessful &&
                        pendingSetupUserId != userId
                )
    ) {
        null
    } else if (userId == authRepository.getCurrentUserId()) {
        userId
    } else {
        null
    }

    // Recreate navigation when the account state changes.
    key(navigationUserId) {
        val navController = rememberNavController()

        LaunchedEffect(reminderRequest, navigationUserId) {
            reminderRequest?.let { (owner, route) ->
                if (navigationUserId == owner && pendingSetupUserId != owner &&
                    route in setOf(AppRoutes.HYDRATION, AppRoutes.CHECK_INS, AppRoutes.WORKOUTS)) {
                    navController.navigate(route) { launchSingleTop = true }
                }
                onReminderConsumed()
            }
        }
        val startDestination = remember {
            when {
                navigationUserId == null ->
                    AppRoutes.LOGIN

                pendingSetupUserId == navigationUserId ->
                    "${AppRoutes.PROFILE}?setup=true"

                else ->
                    AppRoutes.DASHBOARD
            }
        }

        val navBackStackEntry by
        navController.currentBackStackEntryAsState()

        val currentRoute =
            navBackStackEntry?.destination?.route

        val topLevelRoutes = setOf(
            AppRoutes.DASHBOARD,
            AppRoutes.LOGS,
            AppRoutes.AI_COACH,
            AppRoutes.PROGRESS,
            AppRoutes.ACCOUNT_SETTINGS
        )

        val showBottomNavigation =
            navigationUserId != null &&
                    currentRoute in topLevelRoutes

        val navigateToTopLevel: (String) -> Unit = { route ->
            navController.navigate(route) {
                popUpTo(AppRoutes.DASHBOARD) {
                    saveState = true
                }

                launchSingleTop = true
                restoreState = true
            }
        }

        Scaffold(
            bottomBar = {
                if (showBottomNavigation) {
                    BottomNavigationBar(
                        currentRoute = currentRoute,
                        onNavigate = navigateToTopLevel
                    )
                }
            }
        ) { innerPadding ->

            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = modifier.padding(innerPadding)
            ) {
                if (navigationUserId == null) {
                    // Screens available while signed out.
                    composable(AppRoutes.LOGIN) {
                        val loginViewModel: LoginViewModel = viewModel(
                            factory = LoginViewModelFactory(authRepository)
                        )

                        LoginScreen(
                            uiState = loginViewModel.uiState,
                            onEmailChange = loginViewModel::onEmailChange,
                            onPasswordChange = loginViewModel::onPasswordChange,
                            onSignInClick = loginViewModel::signIn,
                            onForgotPasswordClick = {
                                navController.navigate(AppRoutes.PASSWORD_RESET)
                            },
                            onCreateAccountClick = {
                                pendingSetupUserId = null
                                registrationViewModel.resetForm()
                                navController.navigate(AppRoutes.REGISTER)
                            }
                        )
                    }

                    composable(AppRoutes.REGISTER) {
                        RegistrationScreen(
                            onRegistrationSuccess = handleRegistrationSuccess,
                            viewModel = registrationViewModel,
                            onBackClick = {
                                if (!registrationViewModel.uiState.isLoading) {
                                    registrationViewModel.cancelRegistration()
                                    navController.popBackStack()
                                }
                            }
                        )
                    }

                    composable(AppRoutes.PASSWORD_RESET) {
                        val passwordResetViewModel: PasswordResetViewModel =
                            viewModel(
                                factory = PasswordResetViewModelFactory(
                                    authRepository
                                )
                            )

                        val uiState = passwordResetViewModel.uiState

                        LaunchedEffect(uiState.requestSuccessful) {
                            if (uiState.requestSuccessful) {
                                val email = Uri.encode(uiState.email)

                                navController.navigate(
                                    "${AppRoutes.PASSWORD_RESET_SENT}?email=$email"
                                ) {
                                    launchSingleTop = true
                                }

                                passwordResetViewModel.onRequestSuccessHandled()
                            }
                        }

                        PasswordResetScreen(
                            uiState = uiState,
                            onEmailChange =
                                passwordResetViewModel::onEmailChange,
                            onSendResetLinkClick =
                                passwordResetViewModel::sendPasswordReset,
                            onBackToSignInClick = {
                                navController.popBackStack(
                                    AppRoutes.LOGIN,
                                    false
                                )
                            }
                        )
                    }

                    composable(
                        route =
                            "${AppRoutes.PASSWORD_RESET_SENT}?email={email}",
                        arguments = listOf(
                            navArgument("email") {
                                type = NavType.StringType
                                defaultValue = ""
                            }
                        )
                    ) { backStackEntry ->
                        val email =
                            backStackEntry.arguments?.getString("email").orEmpty()

                        PasswordResetSentScreen(
                            email = email,
                            onBackToSignInClick = {
                                navController.popBackStack(
                                    AppRoutes.LOGIN,
                                    false
                                )
                            },
                            onUseDifferentEmailClick = {
                                navController.popBackStack(
                                    AppRoutes.PASSWORD_RESET,
                                    false
                                )
                            }
                        )
                    }
                } else {
                    // Screens available when a signed-in user is detected.
                    composable(AppRoutes.DASHBOARD) {
                        val dashboardViewModel: DashboardViewModel =
                            viewModel(
                                factory = DashboardViewModelFactory(
                                    summaryRepository = summaryRepository,
                                    userRepository = userRepository
                                )
                            )


                        DashboardScreen(
                            uiState = dashboardViewModel.uiState,
                            onRefresh = dashboardViewModel::refresh,

                            onMealsClick = {
                                navController.navigate(AppRoutes.MEALS)
                            },

                            onHydrationClick = {
                                navController.navigate(AppRoutes.HYDRATION)
                            },

                            onStepsClick = {
                                navController.navigate(AppRoutes.STEPS)
                            },

                            onWorkoutsClick = {
                                navController.navigate(AppRoutes.WORKOUTS)
                            },

                            onSleepClick = {
                                navController.navigate(AppRoutes.SLEEP)
                            },

                            onCheckInClick = {
                                navController.navigate(AppRoutes.CHECK_INS)
                            },

                            onEditGoalsClick = {
                                navController.navigate(AppRoutes.GOAL_SETTINGS)
                            },

                            onProgressClick = {
                                navigateToTopLevel(AppRoutes.PROGRESS)
                            },
                            onProfileClick = {
                                navigateToTopLevel(AppRoutes.ACCOUNT_SETTINGS)
                            }
                        )
                    }

                    composable(AppRoutes.LOGS) {
                        LogsScreen(
                            onMealsClick = {
                                navController.navigate(AppRoutes.MEALS)
                            },
                            onHydrationClick = {
                                navController.navigate(AppRoutes.HYDRATION)
                            },
                            onWorkoutsClick = {
                                navController.navigate(AppRoutes.WORKOUTS)
                            },
                            onSleepClick = {
                                navController.navigate(AppRoutes.SLEEP)
                            },
                            onCheckInClick = {
                                navController.navigate(AppRoutes.CHECK_INS)
                            },
                            onStepsClick = {
                                navController.navigate(AppRoutes.STEPS)
                            }
                        )
                    }


                    composable(AppRoutes.AI_COACH) {

                        // Create the AI Coach ViewModel using our shared repository.
                        val coachViewModel: CoachViewModel = viewModel(
                            factory = CoachViewModelFactory(coachRepository)
                        )

                        // Display the chat screen and connect its buttons to the ViewModel.
                        CoachScreen(
                            uiState = coachViewModel.uiState,
                            onQuestionChange = coachViewModel::onQuestionChange,
                            onSend = coachViewModel::sendQuestion,
                            onRetry = coachViewModel::retry
                        )
                    }


                    composable(AppRoutes.PROGRESS) {
                        val progressViewModel: ProgressViewModel = viewModel(
                            factory = ProgressViewModelFactory(summaryRepository)
                        )

                        LaunchedEffect(Unit) {
                            progressViewModel.refresh()
                        }

                        ProgressScreen(
                            uiState = progressViewModel.uiState,
                            onModeChange = progressViewModel::onModeChange,
                            onPrevious = progressViewModel::previous,
                            onNext = progressViewModel::next,
                            onRefresh = progressViewModel::refresh
                        )
                    }

                    composable(AppRoutes.MEALS) {

                        val mealViewModel: MealTrackingViewModel =
                            viewModel(
                                factory = MealTrackingViewModelFactory(
                                    wellnessRepository = wellnessRepository,
                                    userRepository = userRepository
                                )
                            )

                        val mealState = mealViewModel.uiState.value

                        MealTrackingScreen(
                            uiState = mealState,
                            onDateChange = mealViewModel::onDateChange,
                            onMealNameChange = mealViewModel::onMealNameChange,
                            onCaloriesChange = mealViewModel::onCaloriesChange,
                            onLoadDateClick = mealViewModel::loadMeals,
                            onSaveClick = mealViewModel::saveMeal,
                            onEditClick = mealViewModel::editMeal,
                            onDeleteClick = mealViewModel::deleteMeal,
                            onCancelEditClick = mealViewModel::cancelEdit,
                            onBackClick = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(AppRoutes.HYDRATION) {
                        val hydrationViewModel: HydrationViewModel = viewModel(
                            factory = HydrationViewModelFactory(waterRepository, userRepository)
                        )
                        HydrationScreen(
                            uiState = hydrationViewModel.uiState,
                            onDateInputChange = hydrationViewModel::onDateInputChange,
                            onEntryDateChange = hydrationViewModel::onEntryDateChange,
                            onAmountChange = hydrationViewModel::onAmountChange,
                            onRefresh = hydrationViewModel::refresh,
                            onSave = hydrationViewModel::save,
                            onEdit = hydrationViewModel::edit,
                            onCancelEdit = hydrationViewModel::cancelEdit,
                            onDelete = hydrationViewModel::requestDelete,
                            onDismissDelete = hydrationViewModel::dismissDelete,
                            onConfirmDelete = hydrationViewModel::confirmDelete,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(AppRoutes.SLEEP) {
                        val sleepViewModel: SleepViewModel = viewModel(
                            factory = SleepViewModelFactory(wellnessRepository)
                        )

                        SleepScreen(
                            uiState = sleepViewModel.uiState,
                            onBack = { navController.popBackStack() },
                            onDateChange = sleepViewModel::onDateChange,
                            onHoursChange = sleepViewModel::onHoursChange,
                            onMinutesChange = sleepViewModel::onMinutesChange,
                            onSave = sleepViewModel::save,
                            onCancelEdit = sleepViewModel::cancelEditing,
                            onEdit = sleepViewModel::startEditing,
                            onDelete = sleepViewModel::delete,
                            onRetry = sleepViewModel::loadEntries
                        )
                    }

                    composable(AppRoutes.WORKOUTS) {
                        val workoutViewModel: WorkoutViewModel = viewModel(
                            factory = WorkoutViewModelFactory(wellnessRepository)
                        )
                        WorkoutScreen(
                            uiState = workoutViewModel.uiState,
                            onDateChange = workoutViewModel::onDateChange,
                            onTypeChange = workoutViewModel::onTypeChange,
                            onNameChange = workoutViewModel::onNameChange,
                            onDistanceChange = workoutViewModel::onDistanceChange,
                            onDurationChange = workoutViewModel::onDurationChange,
                            onAddSet = workoutViewModel::addSet,
                            onRemoveSet = workoutViewModel::removeSet,
                            onRepsChange = workoutViewModel::onRepsChange,
                            onWeightChange = workoutViewModel::onWeightChange,
                            onHistoryStartChange = workoutViewModel::onHistoryStartChange,
                            onHistoryEndChange = workoutViewModel::onHistoryEndChange,
                            onRefresh = workoutViewModel::refresh,
                            onSave = workoutViewModel::save,
                            onEdit = workoutViewModel::edit,
                            onCancelEdit = workoutViewModel::cancelEdit,
                            onDelete = workoutViewModel::requestDelete,
                            onDismissDelete = workoutViewModel::dismissDelete,
                            onConfirmDelete = workoutViewModel::confirmDelete,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(AppRoutes.CHECK_INS) {
                        val checkInViewModel: CheckInViewModel = viewModel(
                            factory = CheckInViewModelFactory(wellnessRepository, userRepository)
                        )
                        CheckInScreen(
                            uiState = checkInViewModel.uiState,
                            onDateChange = checkInViewModel::onDateChange,
                            onStressChange = checkInViewModel::onStressChange,
                            onMoodChange = checkInViewModel::onMoodChange,
                            onEnergyChange = checkInViewModel::onEnergyChange,
                            onHistoryStartChange = checkInViewModel::onHistoryStartChange,
                            onHistoryEndChange = checkInViewModel::onHistoryEndChange,
                            onRefresh = checkInViewModel::refresh,
                            onSave = checkInViewModel::save,
                            onEdit = checkInViewModel::edit,
                            onCancelEdit = checkInViewModel::cancelEdit,
                            onDelete = checkInViewModel::requestDelete,
                            onDismissDelete = checkInViewModel::dismissDelete,
                            onConfirmDelete = checkInViewModel::confirmDelete,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // Register Steps as its own screen.
                    composable(AppRoutes.STEPS) {
                        StepRoute(
                            authRepository = authRepository,
                            userRepository = userRepository,
                            stepRepository = stepRepository,
                            phoneStepDataSource = phoneStepDataSource,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(AppRoutes.REMINDERS) {
                        val reminders: ReminderPreferencesViewModel = viewModel(
                            factory = ReminderPreferencesViewModelFactory(
                                navigationUserId, reminderPreferencesRepository))
                        ReminderPreferencesScreen(
                            reminders.uiState, reminders::change, reminders::save, reminders::load,
                            onBack = { navController.popBackStack() })
                    }
                    composable(AppRoutes.ACCOUNT_SETTINGS) {
                        NavigationPreview(
                            title = "Account settings",
                            onBack = { navController.popBackStack() }
                        ) {
                            Button(
                                onClick = {
                                    navController.navigate(AppRoutes.PROFILE)
                                }
                            ) {
                                Text("Edit Profile")
                            }

                            Button(
                                onClick = {
                                    navController.navigate(AppRoutes.GOAL_SETTINGS)
                                }
                            ) {
                                Text("Goals & Tracking")
                            }
                            Button(onClick = { navController.navigate(AppRoutes.REMINDERS) }) {
                                Text("Reminders")
                            }

                            Button(
                                onClick = {
                                    pendingSetupUserId = null
                                    onSignOutClick()
                                }
                            ) {
                                Text("Log Out")
                            }

                            Button(
                                onClick = {
                                    navController.navigate(AppRoutes.DELETE_ACCOUNT)
                                }
                            ) {
                                Text("Delete Account")
                            }
                        }
                    }

                    composable(
                        route = "${AppRoutes.PROFILE}?setup={setup}",
                        arguments = listOf(
                            navArgument("setup") {
                                type = NavType.BoolType
                                defaultValue = false
                            }
                        )
                    ) { backStackEntry ->
                        val isSetupFlow =
                            backStackEntry.arguments?.getBoolean("setup") ?: false

                        val profileViewModel: ProfileViewModel = viewModel(
                            factory = ProfileViewModelFactory(
                                userRepository = userRepository,
                                authRepository = authRepository,
                                isSetupFlow = isSetupFlow
                            )
                        )

                        val uiState = profileViewModel.uiState

                        LaunchedEffect(uiState.isSetupComplete) {
                            if (uiState.isSetupComplete) {
                                pendingSetupUserId = null

                                navController.navigate(AppRoutes.DASHBOARD) {
                                    popUpTo(backStackEntry.destination.id) {
                                        inclusive = true
                                    }
                                    launchSingleTop = true
                                }
                            }
                        }

                        ProfileScreen(
                            uiState = uiState,
                            onUsernameChange = profileViewModel::onUsernameChange,
                            onHeightChange = profileViewModel::onHeightChange,
                            onWeightChange = profileViewModel::onWeightChange,
                            onSaveClick = profileViewModel::saveProfile,
                            onRetryClick = profileViewModel::loadProfile,
                            onBackClick = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(AppRoutes.DELETE_ACCOUNT) {
                        val deleteAccountViewModel: DeleteAccountViewModel = viewModel(
                            factory = DeleteAccountViewModelFactory(authRepository)
                        )

                        DeleteAccountScreen(
                            uiState = deleteAccountViewModel.uiState,
                            onPasswordChange = deleteAccountViewModel::onPasswordChange,
                            onDeleteClick = deleteAccountViewModel::deleteAccount,
                            onCancelClick = { navController.popBackStack() }
                        )
                    }

                    composable(AppRoutes.GOAL_SETTINGS) {
                        val goalSettingsViewModel: GoalSettingsViewModel = viewModel(
                            factory = GoalSettingsViewModelFactory(userRepository)
                        )
                        val uiState = goalSettingsViewModel.uiState

                        LaunchedEffect(uiState.saveSuccessful) {
                            if (uiState.saveSuccessful) {
                                navController.popBackStack()
                            }
                        }

                        GoalSettingsScreen(
                            uiState = goalSettingsViewModel.uiState,
                            onCalorieGoalChange = goalSettingsViewModel::onCalorieGoalChange,
                            onWaterGoalChange = goalSettingsViewModel::onWaterGoalChange,
                            onStepGoalChange = goalSettingsViewModel::onStepGoalChange,
                            onSleepGoalChange = goalSettingsViewModel::onSleepGoalChange,
                            onCategoryToggle = goalSettingsViewModel::onCategoryToggle,
                            onSaveClick = goalSettingsViewModel::save,
                            onRetryClick = goalSettingsViewModel::loadProfile,
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}

// Temporary layout shared by the navigation previews.
@Composable
private fun NavigationPreview(
    title: String,
    onBack: (() -> Unit)? = null,
    content: @Composable () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium
        )

        Text("Temporary screen for navigation testing.")

        content()

        if (onBack != null) {
            TextButton(onClick = onBack) {
                Text("Back")
            }
        }
    }
}
