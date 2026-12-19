package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.BreastCareViewModel
import com.example.ui.components.BottomTab
import com.example.ui.components.BreastCareBottomNavBar
import com.example.ui.components.BreastCareNavigationRail
import com.example.ui.screens.BatchPredictionSummaryScreen
import com.example.ui.screens.DatasetPreviewScreen
import com.example.ui.screens.DatasetUploadScreen
import com.example.ui.screens.EditProfileScreen
import com.example.ui.screens.ForgotPasswordScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ModelEvaluationScreen
import com.example.ui.screens.PatientXaiDetailScreen
import com.example.ui.screens.PdfReaderScreen
import com.example.ui.screens.PdfReportScreen
import com.example.ui.screens.PredictionHistoryScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.RegisterScreen
import com.example.ui.screens.ValidationErrorScreen
import com.example.ui.theme.BreastCareTheme

private object Routes {
    const val HOME = "home"
    const val UPLOAD = "upload"
    const val PREDICTIONS = "predictions"
    const val HISTORY = "history"
    const val PROFILE = "profile"

    const val PREVIEW = "preview/{datasetId}"
    const val VALIDATION_ERROR = "validation_error/{datasetId}"
    const val BATCH_DETAIL = "batch/{predictionId}"
    const val PATIENT_XAI = "patient/{predictionId}/{patientRowId}"
    const val PDF_REPORT = "pdf/{predictionId}"
    const val MODEL_EVAL = "model_eval"
    const val EDIT_PROFILE = "edit_profile"
    const val PDF_READER = "pdf_reader"

    fun preview(datasetId: String) = "preview/$datasetId"
    fun validationError(datasetId: String) = "validation_error/$datasetId"
    fun batchDetail(predictionId: String) = "batch/$predictionId"
    fun patientXai(predictionId: String, patientRowId: Long) = "patient/$predictionId/$patientRowId"
    fun pdfReport(predictionId: String) = "pdf/$predictionId"
}

private enum class AuthRoute {
    LOGIN,
    REGISTER,
    FORGOT_PASSWORD,
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: BreastCareViewModel = viewModel()
            val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()

            LaunchedEffect(isDarkMode) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkMode) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        )
                    },
                    navigationBarStyle = if (isDarkMode) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        )
                    },
                )
            }

            BreastCareTheme(darkTheme = isDarkMode) {
                BreastCareRootApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun BreastCareRootApp(viewModel: BreastCareViewModel) {
    val isSeeded by viewModel.isSeedCheckComplete.collectAsStateWithLifecycle()
    val activeUserId by viewModel.activeUserId.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()

    if (!isSeeded) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (activeUserId == null) {
        var authRoute by remember { mutableStateOf(AuthRoute.LOGIN) }
        when (authRoute) {
            AuthRoute.LOGIN -> LoginScreen(
                isDarkMode = isDarkMode,
                onToggleDarkMode = viewModel::toggleDarkMode,
                onLogin = { email, password, onError ->
                    viewModel.login(email, password) { res ->
                        res.onFailure { onError(it.message ?: "Sign in failed.") }
                    }
                },
                onNavigateRegister = { authRoute = AuthRoute.REGISTER },
                onNavigateForgotPassword = { authRoute = AuthRoute.FORGOT_PASSWORD },
            )
            AuthRoute.REGISTER -> RegisterScreen(
                isDarkMode = isDarkMode,
                onToggleDarkMode = viewModel::toggleDarkMode,
                onBack = { authRoute = AuthRoute.LOGIN },
                onRegister = { name, email, password, consent, onError ->
                    viewModel.register(name, email, password, consent) { res ->
                        res.onFailure { onError(it.message ?: "Registration failed.") }
                    }
                },
            )
            AuthRoute.FORGOT_PASSWORD -> ForgotPasswordScreen(
                isDarkMode = isDarkMode,
                onToggleDarkMode = viewModel::toggleDarkMode,
                onBack = { authRoute = AuthRoute.LOGIN },
                onSendRecovery = { email, onDone ->
                    viewModel.requestPasswordRecovery(email, onDone)
                },
            )
        }
        return
    }

    AuthenticatedShell(viewModel = viewModel)
}

@Composable
private fun AuthenticatedShell(viewModel: BreastCareViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val datasets by viewModel.datasets.collectAsStateWithLifecycle()
    val selectedDataset by viewModel.selectedDataset.collectAsStateWithLifecycle()
    val predictions by viewModel.predictions.collectAsStateWithLifecycle()
    val filteredPredictions by viewModel.filteredPredictions.collectAsStateWithLifecycle()
    val activePrediction by viewModel.activePrediction.collectAsStateWithLifecycle()
    val activePatients by viewModel.activePredictionPatients.collectAsStateWithLifecycle()
    val uploadProgress by viewModel.uploadProgress.collectAsStateWithLifecycle()
    val isRunningInference by viewModel.isRunningInference.collectAsStateWithLifecycle()
    val historySearch by viewModel.historySearch.collectAsStateWithLifecycle()
    val historyFilter by viewModel.historyDateFilter.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val backendStatus by viewModel.backendStatus.collectAsStateWithLifecycle()
    val recentPdfs by viewModel.recentPdfs.collectAsStateWithLifecycle()

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val activeTab = BottomTab.entries.firstOrNull { it.route == currentRoute }
    val showPrimaryNav = activeTab != null
    val hasPredictions = predictions.isNotEmpty()

    val navigateToTab: (BottomTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useNavigationRail && showPrimaryNav && activeTab != null) {
                    BreastCareBottomNavBar(
                        currentTab = activeTab,
                        onSelectTab = navigateToTab,
                        hasPredictionHighlight = hasPredictions,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail && showPrimaryNav && activeTab != null) {
                    BreastCareNavigationRail(
                        currentTab = activeTab,
                        onSelectTab = navigateToTab,
                        hasPredictionHighlight = hasPredictions,
                    )
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    enterTransition = {
                        if (isTopLevelRoute(targetState)) {
                            fadeIn(tween(180))
                        } else {
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Start,
                                tween(240),
                            ) + fadeIn(tween(200))
                        }
                    },
                    exitTransition = {
                        if (isTopLevelRoute(targetState)) {
                            fadeOut(tween(150))
                        } else {
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.Start,
                                tween(220),
                            ) + fadeOut(tween(160))
                        }
                    },
                    popEnterTransition = {
                        if (isTopLevelRoute(initialState)) {
                            fadeIn(tween(180))
                        } else {
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.End,
                                tween(240),
                            ) + fadeIn(tween(200))
                        }
                    },
                    popExitTransition = {
                        if (isTopLevelRoute(initialState)) {
                            fadeOut(tween(150))
                        } else {
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.End,
                                tween(220),
                            ) + fadeOut(tween(160))
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                ) {
                    composable(Routes.HOME) {
                        HomeDashboardScreen(
                            user = currentUser,
                            datasets = datasets,
                            predictions = predictions,
                            backendStatus = backendStatus,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onOpenUpload = { navigateToTab(BottomTab.UPLOAD) },
                            onOpenBatchSummary = { predId ->
                                viewModel.selectPrediction(predId)
                                navController.navigate(Routes.batchDetail(predId))
                            },
                            onOpenPdfReport = { predId ->
                                navController.navigate(Routes.pdfReport(predId))
                            },
                            onOpenModelEvaluation = {
                                navController.navigate(Routes.MODEL_EVAL)
                            },
                        )
                    }

                    composable(Routes.UPLOAD) {
                        DatasetUploadScreen(
                            dataset = selectedDataset,
                            uploadProgress = uploadProgress,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onPickUri = { uri ->
                                viewModel.ingestFromUri(context, uri) { entity ->
                                    if (!entity.isValid) {
                                        navController.navigate(Routes.validationError(entity.id))
                                    }
                                }
                            },
                            onLoadSampleValid = {
                                viewModel.ingestSampleDataset(useInvalidSample = false) {}
                            },
                            onLoadSampleInvalid = {
                                viewModel.ingestSampleDataset(useInvalidSample = true) { entity ->
                                    navController.navigate(Routes.validationError(entity.id))
                                }
                            },
                            onCancelUpload = viewModel::cancelUpload,
                            onRemoveSelected = viewModel::clearSelectedDataset,
                            onOpenPreview = { dsId ->
                                navController.navigate(Routes.preview(dsId))
                            },
                            onOpenValidationError = { dsId ->
                                navController.navigate(Routes.validationError(dsId))
                            },
                            onOpenPdfReader = {
                                navController.navigate(Routes.PDF_READER)
                            },
                        )
                    }

                    composable(Routes.PREDICTIONS) {
                        BatchPredictionSummaryScreen(
                            prediction = activePrediction,
                            patients = activePatients,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onBack = null,
                            onInspectPatient = { patientRowId ->
                                activePrediction?.id?.let { predId ->
                                    navController.navigate(Routes.patientXai(predId, patientRowId))
                                }
                            },
                            onExportPdf = { predId ->
                                navController.navigate(Routes.pdfReport(predId))
                            },
                            onOpenModelEvaluation = {
                                navController.navigate(Routes.MODEL_EVAL)
                            },
                            onGoToUpload = { navigateToTab(BottomTab.UPLOAD) },
                        )
                    }

                    composable(Routes.HISTORY) {
                        PredictionHistoryScreen(
                            predictions = filteredPredictions,
                            searchQuery = historySearch,
                            dateFilter = historyFilter,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onSearchQueryChange = viewModel::updateHistorySearch,
                            onFilterChange = viewModel::updateHistoryFilter,
                            onOpenPdfReport = { predId ->
                                navController.navigate(Routes.pdfReport(predId))
                            },
                            onOpenBatchSummary = { predId ->
                                viewModel.selectPrediction(predId)
                                navController.navigate(Routes.batchDetail(predId))
                            },
                            onDeletePrediction = viewModel::deletePrediction,
                        )
                    }

                    composable(Routes.PROFILE) {
                        ProfileSettingsScreen(
                            user = currentUser,
                            datasetCount = datasets.size,
                            predictionCount = predictions.size,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onSetDarkMode = viewModel::setDarkMode,
                            onEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                            onDeleteDatasets = viewModel::deleteAllDatasets,
                            onDeletePredictions = viewModel::deleteAllPredictions,
                            onDeleteAccount = viewModel::deleteAccount,
                            onLogout = viewModel::logout,
                        )
                    }

                    composable(
                        route = Routes.PREVIEW,
                        arguments = listOf(navArgument("datasetId") { type = NavType.StringType }),
                    ) { entry ->
                        val datasetId = entry.arguments?.getString("datasetId").orEmpty()
                        val dataset by viewModel.observeDatasetById(datasetId).collectAsStateWithLifecycle(initialValue = null)
                        DatasetPreviewScreen(
                            dataset = dataset,
                            isRunningInference = isRunningInference,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onBack = { navController.popBackStack() },
                            onRunPrediction = { dsId ->
                                viewModel.runPrediction(dsId) { pred ->
                                    navController.navigate(Routes.batchDetail(pred.id)) {
                                        popUpTo(Routes.UPLOAD)
                                    }
                                }
                            },
                        )
                    }

                    composable(
                        route = Routes.VALIDATION_ERROR,
                        arguments = listOf(navArgument("datasetId") { type = NavType.StringType }),
                    ) { entry ->
                        val datasetId = entry.arguments?.getString("datasetId").orEmpty()
                        val dataset by viewModel.observeDatasetById(datasetId).collectAsStateWithLifecycle(initialValue = null)
                        ValidationErrorScreen(
                            dataset = dataset,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onBack = { navController.popBackStack() },
                            onUploadCorrected = { navController.popBackStack() },
                        )
                    }

                    composable(
                        route = Routes.BATCH_DETAIL,
                        arguments = listOf(navArgument("predictionId") { type = NavType.StringType }),
                    ) { entry ->
                        val predictionId = entry.arguments?.getString("predictionId").orEmpty()
                        val prediction by viewModel.observePredictionById(predictionId).collectAsStateWithLifecycle(initialValue = null)
                        val patients by viewModel.observePatientsByPredictionId(predictionId).collectAsStateWithLifecycle(initialValue = emptyList())
                        BatchPredictionSummaryScreen(
                            prediction = prediction,
                            patients = patients,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onBack = { navController.popBackStack() },
                            onInspectPatient = { patientRowId ->
                                navController.navigate(Routes.patientXai(predictionId, patientRowId))
                            },
                            onExportPdf = { predId ->
                                navController.navigate(Routes.pdfReport(predId))
                            },
                            onOpenModelEvaluation = {
                                navController.navigate(Routes.MODEL_EVAL)
                            },
                            onGoToUpload = { navigateToTab(BottomTab.UPLOAD) },
                        )
                    }

                    composable(
                        route = Routes.PATIENT_XAI,
                        arguments = listOf(
                            navArgument("predictionId") { type = NavType.StringType },
                            navArgument("patientRowId") { type = NavType.LongType },
                        ),
                    ) { entry ->
                        val predictionId = entry.arguments?.getString("predictionId").orEmpty()
                        val patientRowId = entry.arguments?.getLong("patientRowId") ?: -1L
                        val patients by viewModel.observePatientsByPredictionId(predictionId).collectAsStateWithLifecycle(initialValue = emptyList())
                        val patient = patients.firstOrNull { it.id == patientRowId }
                        PatientXaiDetailScreen(
                            patient = patient,
                            predictionId = predictionId,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onBack = { navController.popBackStack() },
                            onOpenPdfReport = { predId ->
                                navController.navigate(Routes.pdfReport(predId))
                            },
                        )
                    }

                    composable(
                        route = Routes.PDF_REPORT,
                        arguments = listOf(navArgument("predictionId") { type = NavType.StringType }),
                    ) { entry ->
                        val predictionId = entry.arguments?.getString("predictionId").orEmpty()
                        val prediction by viewModel.observePredictionById(predictionId).collectAsStateWithLifecycle(initialValue = null)
                        val patients by viewModel.observePatientsByPredictionId(predictionId).collectAsStateWithLifecycle(initialValue = emptyList())
                        PdfReportScreen(
                            prediction = prediction,
                            patients = patients,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onBack = { navController.popBackStack() },
                            onDownloadToUri = { uri, pred, list ->
                                viewModel.exportPdfToUri(context, uri, pred, list)
                            },
                            onShareReport = { pred, list ->
                                viewModel.prepareSharePdfUri(context, pred, list) { shareUri ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/pdf"
                                        putExtra(Intent.EXTRA_STREAM, shareUri)
                                        putExtra(Intent.EXTRA_SUBJECT, "BreastCare AI Report - ${pred.id}")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, "Share Clinical PDF Report"),
                                    )
                                }
                            },
                        )
                    }

                    composable(Routes.MODEL_EVAL) {
                        ModelEvaluationScreen(
                            backendStatus = backendStatus,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable(Routes.PDF_READER) {
                        PdfReaderScreen(
                            recentPdfs = recentPdfs,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onBack = { navController.popBackStack() },
                            onDocumentOpened = viewModel::addRecentPdf,
                            onRemoveRecent = viewModel::removeRecentPdf,
                        )
                    }

                    composable(Routes.EDIT_PROFILE) {
                        EditProfileScreen(
                            user = currentUser,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onBack = { navController.popBackStack() },
                            onSaveProfile = viewModel::updateProfile,
                            onUpdatePassword = viewModel::changePassword,
                            onDeleteAccount = viewModel::deleteAccount,
                        )
                    }
                }
            }
        }
    }
}

private fun isTopLevelRoute(entry: NavBackStackEntry): Boolean {
    val route = entry.destination.route
    return BottomTab.entries.any { it.route == route }
}
