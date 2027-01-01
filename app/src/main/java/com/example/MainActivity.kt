package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.configureAppCheck
import com.example.core.resolveBestGooglePhotoUrl
import com.example.core.signOutGoogle
import com.example.data.SuperEduRepository
import com.example.data.cloud.FirestoreSyncRepository
import com.example.data.local.SuperEduDatabase
import com.example.data.local.ThemePreferences
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import com.example.ui.components.AnimatedSuperRasLogo
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.FloatingDoubtFab
import com.example.ui.components.FloatingPillBottomNav
import com.example.ui.components.SmartImage
import com.example.ui.components.StatusToastBanner
import com.example.ui.screens.*
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.DarkOrangeGlow
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianTextPrimary
import com.example.ui.theme.ObsidianTextSecondary
import com.example.ui.theme.PitchBlackCanvas
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SkyBlueGlow
import com.example.ui.theme.SuperEduTheme
import com.example.ui.theme.WarmGold
import com.example.util.AppNotificationHelper
import com.example.viewmodel.AppScreen
import com.example.viewmodel.EXAM_CATALOG
import com.example.viewmodel.MainTab
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.ToolDestination
import kotlinx.coroutines.launch
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase calls
        runCatching { configureAppCheck(this, intent) }

        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val themePrefs = remember(context) { ThemePreferences(context.applicationContext) }
            val themeMode by themePrefs.themeMode.collectAsStateWithLifecycle(initialValue = AppThemeMode.DARK)
            val isLightBar = themeMode == AppThemeMode.LIGHT

            LaunchedEffect(isLightBar) {
                if (isLightBar) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    )
                }
            }

            SuperEduTheme(themeMode = themeMode) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNavigationRoot(themePrefs = themePrefs)
                }
            }
        }
    }
}

@Composable
private fun AppNavigationRoot(themePrefs: ThemePreferences) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val firebaseReady = remember(context) {
        runCatching {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        }.getOrDefault(false)
    }
    var splashDone by rememberSaveable { mutableStateOf(false) }
    var splashVariant by rememberSaveable { mutableIntStateOf(-1) }
    LaunchedEffect(Unit) {
        if (splashVariant < 0) {
            splashVariant = themePrefs.consumeNextSplashVariant(5)
        }
    }
    var currentUser by remember(firebaseReady) {
        mutableStateOf(
            if (firebaseReady) runCatching { Firebase.auth.currentUser }.getOrNull() else null
        )
    }

    DisposableEffect(firebaseReady) {
        if (!firebaseReady) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            val authInstance = runCatching { Firebase.auth }.getOrNull()
            currentUser = authInstance?.currentUser
            runCatching { authInstance?.addAuthStateListener(listener) }
            onDispose {
                runCatching { authInstance?.removeAuthStateListener(listener) }
            }
        }
    }

    when {
        !splashDone && splashVariant < 0 -> {
            Box(modifier = Modifier.fillMaxSize().background(PitchBlackCanvas))
        }
        !splashDone -> {
            SplashScreen(
                variantIndex = splashVariant,
                isReturningUser = currentUser != null,
                onFinished = { splashDone = true }
            )
        }
        currentUser == null -> {
            AuthSignUpScreen(
                firebaseReady = firebaseReady,
                onAuthSuccess = { signedInUser ->
                    currentUser = signedInUser
                    val bestName = signedInUser.displayName ?: signedInUser.email?.substringBefore("@")
                    val bestPhoto = resolveBestGooglePhotoUrl(signedInUser)
                    scope.launch {
                        themePrefs.setCachedAuthProfile(bestName, bestPhoto)
                    }
                }
            )
        }
        else -> {
            val user = currentUser!!
            key(user.uid) {
                AuthenticatedSuperEduHost(
                    user = user,
                    themePrefs = themePrefs,
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedSuperEduHost(
    user: FirebaseUser,
    themePrefs: ThemePreferences,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        AppNotificationHelper.ensureChannel(context)
        com.example.util.BroadcastSyncJobService.schedule(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val isTestingMode = false
    val effectiveUid = user.uid
    val initialPhoto = remember(effectiveUid) { resolveBestGooglePhotoUrl(user) }
    val initialName = remember(effectiveUid) {
        user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")
            ?: "Student"
    }

    val vm: MainViewModel = viewModel(
        key = effectiveUid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(databaseId)
                val localDb = SuperEduDatabase.getInstance(app)
                MainViewModel(
                    repository = SuperEduRepository(localDb.dao()),
                    themePrefs = themePrefs,
                    cloudRepo = FirestoreSyncRepository(firestore),
                    currentUserId = effectiveUid,
                    authDisplayName = initialName,
                    authEmail = user.email,
                    initialPhotoUrl = initialPhoto,
                    isTestingMode = isTestingMode,
                    onNewBroadcast = { n ->
                        AppNotificationHelper.showBroadcastNotification(
                            context = app,
                            notificationId = (n.cloudId.hashCode()).takeIf { it != 0 } ?: n.id.toInt(),
                            title = n.title,
                            body = n.message,
                            imageUrl = n.imageUrl,
                            linkUrl = n.linkUrl,
                            isWelcome = n.notifType.equals("welcome", ignoreCase = true)
                        )
                    }
                )
            }
        }
    )

    LaunchedEffect(effectiveUid) {
        vm.updateAuthProfile(initialName, initialPhoto)
        runCatching {
            user.reload().await()
            val refreshed = Firebase.auth.currentUser
            if (refreshed != null && refreshed.uid == user.uid) {
                vm.updateAuthProfile(
                    displayName = refreshed.displayName ?: refreshed.email?.substringBefore("@"),
                    photoUrl = resolveBestGooglePhotoUrl(refreshed)
                )
            }
        }
    }

    SuperEduApp(
        vm = vm,
        currentUid = effectiveUid,
        onSignOut = {
            scope.launch {
                themePrefs.clearCachedAuthProfile()
            }
            signOutGoogle(credentialManager = credentialManager, scope = scope)
        }
    )
}

@Composable
private fun SuperEduApp(
    vm: MainViewModel,
    currentUid: String,
    onSignOut: () -> Unit,
) {
    val currentScreen by vm.currentScreen.collectAsStateWithLifecycle()
    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val selectedExamId by vm.selectedExamId.collectAsStateWithLifecycle()
    val selectedExamIds by vm.selectedExamIds.collectAsStateWithLifecycle()
    val toolDestination by vm.toolDestination.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()

    val studentName by vm.studentDisplayName.collectAsStateWithLifecycle()
    val userPhotoUrl by vm.userPhotoUrl.collectAsStateWithLifecycle()
    val userNickname by vm.userNickname.collectAsStateWithLifecycle()
    val userDistrict by vm.userDistrict.collectAsStateWithLifecycle()
    val userEmail by vm.userEmail.collectAsStateWithLifecycle()
    val userMobile by vm.userMobile.collectAsStateWithLifecycle()
    val cloudSyncLabel by vm.cloudSyncLabel.collectAsStateWithLifecycle()
    val allUsers by vm.allUsers.collectAsStateWithLifecycle()
    val cloudUsers by vm.cloudUsers.collectAsStateWithLifecycle()
    val batches by vm.batches.collectAsStateWithLifecycle()
    val lectures by vm.lectures.collectAsStateWithLifecycle()
    val videoProgress by vm.videoProgress.collectAsStateWithLifecycle()
    val currentAffairs by vm.currentAffairs.collectAsStateWithLifecycle()
    val questions by vm.questions.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val vocabCards by vm.vocabCards.collectAsStateWithLifecycle()
    val chatMessages by vm.chatMessages.collectAsStateWithLifecycle()
    val cloudChatMessages by vm.cloudChatMessages.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val customTrackItems by vm.customTrackItems.collectAsStateWithLifecycle()
    val enrolledBatchIds by vm.enrolledBatchIds.collectAsStateWithLifecycle()
    val customCourseLectureIds by vm.customCourseLectureIds.collectAsStateWithLifecycle()
    val aiTrickState by vm.aiTrickState.collectAsStateWithLifecycle()
    val savedTricks by vm.savedTricks.collectAsStateWithLifecycle()
    val pdfLibrary by vm.pdfLibrary.collectAsStateWithLifecycle()
    val omrTests by vm.omrTests.collectAsStateWithLifecycle()
    val publishedOmrTests by vm.publishedOmrTests.collectAsStateWithLifecycle()
    val rajasthanSlides by vm.rajasthanSlides.collectAsStateWithLifecycle()
    val mainsScorecards by vm.mainsScorecards.collectAsStateWithLifecycle()
    val cloudScorecards by vm.cloudScorecards.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    var showSmartTools by rememberSaveable { mutableStateOf(false) }

    val pendingLecture by vm.pendingLectureForSelector.collectAsStateWithLifecycle()
    val activeLecture by vm.activeLecture.collectAsStateWithLifecycle()
    val activeEngine by vm.activePlayerEngine.collectAsStateWithLifecycle()
    val enrollments by vm.enrollments.collectAsStateWithLifecycle()
    val courseDoubts by vm.courseDoubts.collectAsStateWithLifecycle()
    val testSeriesList by vm.testSeriesList.collectAsStateWithLifecycle()
    val seriesTestsList by vm.seriesTestsList.collectAsStateWithLifecycle()
    val seriesQuestionsList by vm.seriesQuestionsList.collectAsStateWithLifecycle()
    val activeCourseStudy by vm.activeCourseStudy.collectAsStateWithLifecycle()
    val activeFullScreenPdf by vm.activeFullScreenPdf.collectAsStateWithLifecycle()
    val showCurrentAffairsScreen by vm.showCurrentAffairsScreen.collectAsStateWithLifecycle()
    val activeSeriesTestRunner by vm.activeSeriesTestRunner.collectAsStateWithLifecycle()

    val showDoubtSheet by vm.showDoubtSheet.collectAsStateWithLifecycle()
    val showSavedVault by vm.showSavedVault.collectAsStateWithLifecycle()
    val showAdminPanel by vm.showAdminPanel.collectAsStateWithLifecycle()
    var showProfileEditScreen by rememberSaveable { mutableStateOf(false) }
    var showGalleryVideoTrial by remember { mutableStateOf(false) }
    var galleryOpenedFromAdminPanel by remember { mutableStateOf(false) }
    val showPinkOmrPage by vm.showPinkOmrPage.collectAsStateWithLifecycle()
    val showMainsEvalScreen by vm.showMainsEvalScreen.collectAsStateWithLifecycle()
    val showNotifications by vm.showNotificationsSheet.collectAsStateWithLifecycle()
    val showMainsDialog by vm.showMainsDialog.collectAsStateWithLifecycle()
    val omrOverride by vm.activeOmrOverride.collectAsStateWithLifecycle()
    val launchOmrNow by vm.launchOmrImmediately.collectAsStateWithLifecycle()

    val doubtState by vm.doubtState.collectAsStateWithLifecycle()
    val aiQuizState by vm.aiQuizState.collectAsStateWithLifecycle()
    val mainsEvalState by vm.mainsEvalState.collectAsStateWithLifecycle()
    val generatedPaper by vm.generatedPaper.collectAsStateWithLifecycle()
    val isGeneratingPaper by vm.isGeneratingPaper.collectAsStateWithLifecycle()
    val rajVisualInsight by vm.rajVisualInsight.collectAsStateWithLifecycle()
    val rajVisualLoading by vm.rajVisualLoading.collectAsStateWithLifecycle()
    val rajVisualError by vm.rajVisualError.collectAsStateWithLifecycle()
    val confettiBurstId by vm.confettiBurstId.collectAsStateWithLifecycle()
    val statusToast by vm.statusToast.collectAsStateWithLifecycle()
    val backupJson by vm.backupJsonPreview.collectAsStateWithLifecycle()
    val publicGroupMessages by vm.publicGroupMessages.collectAsStateWithLifecycle()
    val cloudFlowcharts by vm.cloudFlowcharts.collectAsStateWithLifecycle()
    val flowchartReadIds by vm.flowchartReadIds.collectAsStateWithLifecycle()
    val flowchartBookmarkedIds by vm.flowchartBookmarkedIds.collectAsStateWithLifecycle()
    val homeConfig by vm.homeConfig.collectAsStateWithLifecycle()
    val uiOverrides = remember(homeConfig?.tileOverridesJson) {
        com.example.util.AppUiOverrides.fromJson(homeConfig?.tileOverridesJson)
    }
    var showAppCustomizer by remember { mutableStateOf(false) }
    var showProServicesHub by remember { mutableStateOf(false) }
    var activeProModule by remember { mutableStateOf<com.example.ui.screens.pro.ProModule?>(null) }
    val proContext = LocalContext.current
    val proController = remember(currentUid, vm.isRuntimeAdmin) {
        com.example.viewmodel.ProServicesController(
            context = proContext.applicationContext,
            currentUid = currentUid,
            isAdmin = vm.isRuntimeAdmin,
            onRewardXp = { xp, mins -> vm.rewardXp(xp, mins) },
            onToast = { msg -> vm.showToast(msg) }
        )
    }
    DisposableEffect(proController) {
        onDispose { proController.dispose() }
    }
    val trustController = remember(currentUid, vm.isRuntimeAdmin) {
        com.example.viewmodel.TrustAndScholarshipController(
            context = proContext.applicationContext,
            currentUid = currentUid,
            isAdmin = vm.isRuntimeAdmin,
            onRewardXp = { xp, mins -> vm.rewardXp(xp, mins) },
            onToast = { msg -> vm.showToast(msg) }
        )
    }
    DisposableEffect(trustController) {
        onDispose { trustController.dispose() }
    }
    val proLocalState by proController.local.collectAsStateWithLifecycle()
    val daysLeftToExam = remember(proLocalState.targetExamMillis) {
        ((proLocalState.targetExamMillis - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0L)
    }
    val trustPyqPapers by trustController.pyqPapers.collectAsStateWithLifecycle()
    val trustToppersCopies by trustController.toppersCopies.collectAsStateWithLifecycle()
    var activeRoyalScreen by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(studentName, userDistrict, selectedExamId, stats.xpPoints, stats.streakDays, userPhotoUrl) {
        proController.syncMyLeaderboard(
            displayName = studentName,
            district = userDistrict,
            selectedExamId = selectedExamId,
            xpPoints = stats.xpPoints.toLong(),
            streakDays = stats.streakDays.toLong().coerceAtLeast(1L),
            photoUrl = userPhotoUrl.orEmpty()
        )
    }
    val battleSessionState by vm.battleSessionState.collectAsStateWithLifecycle()

    LaunchedEffect(statusToast) {
        if (statusToast != null) {
            delay(2400)
            vm.clearToast()
        }
    }

    val activeExam = remember(selectedExamId) {
        EXAM_CATALOG.find { it.id == selectedExamId } ?: EXAM_CATALOG.first()
    }
    val activeExams = remember(selectedExamIds) {
        EXAM_CATALOG.filter { it.id in selectedExamIds }.ifEmpty { listOf(activeExam) }
    }

    // Centralized BackHandler so Back never abruptly exits app from sub-screens or non-Home tabs
    BackHandler(enabled = drawerState.isOpen && !showAdminPanel && !showProServicesHub && activeRoyalScreen == null && !showProfileEditScreen && !showGalleryVideoTrial && activeFullScreenPdf == null && activeLecture == null && activeCourseStudy == null && activeSeriesTestRunner == null && !showCurrentAffairsScreen) {
        drawerScope.launch { drawerState.close() }
    }
    BackHandler(enabled = !drawerState.isOpen && currentScreen == AppScreen.MAIN && selectedTab != MainTab.HOME && !showAdminPanel && !showProServicesHub && activeRoyalScreen == null && !showProfileEditScreen && !showGalleryVideoTrial && activeFullScreenPdf == null && activeLecture == null && activeCourseStudy == null && activeSeriesTestRunner == null && !showCurrentAffairsScreen && !showPinkOmrPage && !showMainsEvalScreen) {
        vm.selectTab(MainTab.HOME)
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when {
            showProfileEditScreen -> {
                ProfileEditScreen(
                    initialName = studentName,
                    initialNickname = userNickname,
                    initialDistrict = userDistrict,
                    initialEmail = userEmail,
                    initialMobile = userMobile,
                    initialPhotoUrl = userPhotoUrl,
                    onSaveProfile = { name, nick, dist, mail, mob, photo ->
                        vm.updateStudentProfile(
                            displayName = name,
                            nickname = nick,
                            district = dist,
                            email = mail,
                            mobileNumber = mob,
                            photoUrl = photo,
                            onSaved = { showProfileEditScreen = false }
                        )
                    },
                    onDismiss = { showProfileEditScreen = false }
                )
            }
            activeFullScreenPdf != null -> {
                val req = activeFullScreenPdf!!
                BackHandler { vm.closeFullScreenPdf() }
                FullScreenPdfViewerScreen(
                    title = req.title,
                    pdfUrl = req.url,
                    onBack = vm::closeFullScreenPdf
                )
            }
            activeSeriesTestRunner != null -> {
                val test = activeSeriesTestRunner!!
                BackHandler { vm.closeSeriesTestRunner() }
                val qList = remember(seriesQuestionsList, test.cloudId) {
                    seriesQuestionsList.filter { it.testCloudId == test.cloudId }
                }
                SeriesTestRunnerScreen(
                    test = test,
                    questions = qList,
                    onFinishRewardXp = { xp ->
                        vm.rewardXp(xp, 10)
                        vm.triggerConfetti()
                    },
                    onClose = vm::closeSeriesTestRunner
                )
            }
            showGalleryVideoTrial -> {
                AdminGalleryVideoScreen(
                    isAdmin = vm.isRuntimeAdmin,
                    skipPasswordGate = galleryOpenedFromAdminPanel,
                    batches = batches,
                    onPublishLectureToCourse = { lec -> vm.adminSaveLecture(lec) },
                    onBack = {
                        showGalleryVideoTrial = false
                        galleryOpenedFromAdminPanel = false
                    }
                )
            }
            showAppCustomizer -> {
                AppCustomizerScreen(
                    currentConfig = homeConfig,
                    onSave = vm::saveHomeConfig,
                    onBack = { showAppCustomizer = false }
                )
            }
            showProServicesHub -> {
                com.example.ui.screens.pro.ProServicesHubScreen(
                    controller = proController,
                    activeModule = activeProModule,
                    onOpenModule = { activeProModule = it },
                    studentName = studentName,
                    district = userDistrict,
                    examLabel = activeExam.title,
                    selectedExamId = selectedExamId,
                    xpPoints = stats.xpPoints.toLong(),
                    streakDays = stats.streakDays.toLong().coerceAtLeast(1L),
                    photoUrl = userPhotoUrl.orEmpty(),
                    batches = batches,
                    questions = questions,
                    onToggleMistake = vm::markQuestionMistake,
                    onToggleBookmark = vm::toggleQuestionBookmark,
                    onRewardXp = vm::rewardXp,
                    onToast = vm::showToast,
                    onBack = {
                        activeProModule = null
                        showProServicesHub = false
                    },
                    trustController = trustController,
                    onOpenPdf = { t, u -> vm.openFullScreenPdf(t, u) }
                )
            }
            activeRoyalScreen == "search" -> {
                com.example.ui.screens.royal.GlobalSearchScreen(
                    batches = batches,
                    pdfs = pdfLibrary,
                    questions = questions,
                    affairs = currentAffairs,
                    pyqPapers = trustPyqPapers,
                    toppersCopies = trustToppersCopies,
                    onOpenBatch = { b ->
                        activeRoyalScreen = null
                        vm.openCourseStudy(b)
                    },
                    onOpenPdf = { t, u -> vm.openFullScreenPdf(t, u) },
                    onOpenAffairs = {
                        activeRoyalScreen = null
                        vm.setShowCurrentAffairs(true)
                    },
                    onOpenTests = {
                        activeRoyalScreen = null
                        vm.selectTab(MainTab.TESTS)
                    },
                    onBack = { activeRoyalScreen = null },
                    onOpenLibrary = {
                        activeRoyalScreen = null
                        vm.selectTab(MainTab.LIBRARY)
                    }
                )
            }
            activeRoyalScreen == "map_quiz" -> {
                com.example.ui.screens.royal.RajasthanMapQuizScreen(
                    onRewardXp = vm::rewardXp,
                    onToast = vm::showToast,
                    onBack = { activeRoyalScreen = null }
                )
            }
            activeRoyalScreen == "flashcards" -> {
                com.example.ui.screens.royal.FlashcardsScreen(
                    onRewardXp = vm::rewardXp,
                    onToast = vm::showToast,
                    onBack = { activeRoyalScreen = null }
                )
            }
            activeRoyalScreen == "audio_revision" -> {
                com.example.ui.screens.royal.AudioRevisionScreen(
                    slides = rajasthanSlides,
                    affairs = currentAffairs,
                    onBack = { activeRoyalScreen = null }
                )
            }
            activeRoyalScreen == "callback" -> {
                com.example.ui.screens.royal.TeacherCallbackScreen(
                    studentName = studentName,
                    defaultMobile = userMobile,
                    onToast = vm::showToast,
                    onBack = { activeRoyalScreen = null }
                )
            }
            showAdminPanel -> {
                AdminPanelScreen(
                    users = allUsers,
                    cloudUsers = cloudUsers,
                    batches = batches,
                    lectures = lectures,
                    omrTests = omrTests,
                    currentAffairs = currentAffairs,
                    questions = questions,
                    notifications = notifications,
                    rajasthanSlides = rajasthanSlides,
                    adminScorecards = cloudScorecards,
                    localScorecards = mainsScorecards,
                    cloudChatMessages = cloudChatMessages,
                    localChatMessages = chatMessages,
                    pdfCount = pdfLibrary.size,
                    backupJson = backupJson,
                    onBack = { vm.setShowAdminPanel(false) },
                    onSaveBatch = vm::adminSaveBatch,
                    onDeleteBatch = vm::adminDeleteBatch,
                    onSaveLecture = { l -> vm.adminSaveLecture(l) },
                    onDeleteLecture = vm::adminDeleteLecture,
                    onSaveOmrTest = vm::adminSaveOmrTest,
                    onDeleteOmrTest = vm::adminDeleteOmrTest,
                    onSaveAffair = vm::adminSaveCurrentAffair,
                    onDeleteAffair = vm::adminDeleteCurrentAffair,
                    onSaveQuestion = vm::adminSaveQuestion,
                    onDeleteQuestion = vm::adminDeleteQuestion,
                    onSaveRajSlide = vm::adminSaveRajSlide,
                    onDeleteRajSlide = vm::adminDeleteRajSlide,
                    onRestore50Slides = vm::adminRestore50Slides,
                    onDeleteScorecard = vm::adminDeleteScorecard,
                    onSendBroadcast = vm::adminSendBroadcast,
                    onDeleteNotification = vm::adminDeleteNotification,
                    onDeleteCloudChat = vm::adminDeleteCloudChat,
                    onDeleteLocalChat = vm::adminDeleteLocalChat,
                    onDeleteUser = vm::adminDeleteUser,
                    onRefreshBackup = vm::refreshBackupPreview,
                    onGetExportJson = vm::getExportJson,
                    onImportJson = vm::importBackupJson,
                    onResetData = vm::resetAuthenticData,
                    enrollments = enrollments,
                    courseDoubts = courseDoubts,
                    testSeriesList = testSeriesList,
                    seriesTestsList = seriesTestsList,
                    seriesQuestionsList = seriesQuestionsList,
                    onToggleBlockEnrollment = vm::adminToggleBlockEnrollment,
                    onReplyCourseDoubt = { bCid, msg -> vm.sendCourseDoubt(bCid, msg, isTeacher = true) },
                    onSaveTestSeries = vm::adminSaveTestSeries,
                    onDeleteTestSeries = vm::adminDeleteTestSeries,
                    onSaveSeriesTest = vm::adminSaveSeriesTest,
                    onDeleteSeriesTest = vm::adminDeleteSeriesTest,
                    onSaveSeriesQuestion = vm::adminSaveSeriesQuestion,
                    onDeleteSeriesQuestion = vm::adminDeleteSeriesQuestion,
                    onBulkImportQuestionsJson = vm::adminBulkImportQuestionsJson,
                    onSyncAll50Slides = vm::adminSyncAll50SlidesToCloud,
                    isCloudAdminSignedIn = !vm.isTestingMode && vm.authEmail?.equals("mohitkansana82@gmail.com", ignoreCase = true) == true,
                    onOpenGalleryVideoTrial = {
                        galleryOpenedFromAdminPanel = true
                        showGalleryVideoTrial = true
                    },
                    homeConfig = homeConfig,
                    onSaveHomeConfig = vm::saveHomeConfig,
                    onOpenAppCustomizer = { showAppCustomizer = true },
                    proController = proController,
                    trustController = trustController
                )
            }
            showMainsEvalScreen -> {
                BackHandler { vm.setShowMainsEval(false) }
                MainsEvaluationScreen(
                    evalState = mainsEvalState,
                    generatedPaper = generatedPaper,
                    isGeneratingPaper = isGeneratingPaper,
                    scorecards = mainsScorecards,
                    onBack = { vm.setShowMainsEval(false) },
                    onGeneratePaper = vm::generateMainsPaper,
                    onEvaluate = vm::evaluateMainsCopy,
                    onResetEval = vm::resetMainsEval
                )
            }
            showPinkOmrPage -> {
                BackHandler { vm.setShowPinkOmrPage(false) }
                PinkOmrPage(
                    onlineTests = publishedOmrTests,
                    onBack = { vm.setShowPinkOmrPage(false) },
                    onRewardXp = vm::rewardXp,
                    onTriggerConfetti = vm::triggerConfetti
                )
            }
            showCurrentAffairsScreen -> {
                BackHandler { vm.setShowCurrentAffairs(false) }
                CurrentAffairsScreen(
                    affairs = currentAffairs,
                    onToggleBookmark = vm::toggleAffairBookmark,
                    onBack = { vm.setShowCurrentAffairs(false) }
                )
            }
            activeLecture != null -> {
                val lec = activeLecture!!
                VideoPlayerScreen(
                    lecture = lec,
                    engineMode = activeEngine,
                    savedProgress = videoProgress.find { it.lectureId == lec.id },
                    chatMessages = chatMessages.filter { it.lectureId == lec.id || it.lectureId == 1L },
                    lectureNotes = notes.filter { it.lectureId == lec.id },
                    onBack = vm::closeVideoPlayer,
                    onSwitchEngine = vm::switchPlayerEngine,
                    onOpenFullPdf = vm::openFullScreenPdf,
                    onToggleCompleted = { done -> vm.toggleLectureCompleted(lec, done) },
                    onSavePosition = { pos, dur -> vm.saveVideoPosition(lec.id, pos, dur) },
                    onSendChat = { msg, time -> vm.sendChat(lec.id, msg, time) },
                    onSaveNote = { sec, txt -> vm.saveTimestampNote(lec.id, sec, txt) },
                    onDeleteNote = vm::deleteNote
                )
            }
            activeCourseStudy != null -> {
                val studyBatch = activeCourseStudy!!
                BackHandler { vm.closeCourseStudy() }
                CourseStudyScreen(
                    batch = studyBatch,
                    lectures = lectures,
                    tests = seriesTestsList,
                    questions = seriesQuestionsList,
                    doubts = courseDoubts,
                    isAdmin = vm.isRuntimeAdmin,
                    currentUid = currentUid,
                    publicGroupMessages = publicGroupMessages,
                    onSendPublicGroupMessage = vm::sendPublicGroupMessage,
                    onTogglePublicGoodDoubt = vm::togglePublicGroupGoodDoubt,
                    onDeletePublicGroupMessage = vm::deletePublicGroupMessage,
                    onBack = vm::closeCourseStudy,
                    onPlayLecture = vm::requestPlayLecture,
                    onOpenFullPdf = vm::openFullScreenPdf,
                    onStartTest = vm::openSeriesTestRunner,
                    onSendDoubt = { msg, isTeacher ->
                        val cid = studyBatch.cloudId.ifBlank { "local_batch_${studyBatch.id}" }
                        vm.sendCourseDoubt(cid, msg, isTeacher)
                    },
                    onAdminOpenContentAdder = { vm.setShowAdminPanel(true) }
                )
            }
            else -> {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        (fadeIn(tween(300)) + slideInHorizontally { it / 6 }) togetherWith
                            (fadeOut(tween(240)) + slideOutHorizontally { -it / 6 })
                    },
                    label = "rootScreenTransition"
                ) { screen ->
                    when (screen) {
                        AppScreen.EXAM_CHOICE -> ExamChoiceScreen(
                            initialSelectedIds = selectedExamIds,
                            onContinueMulti = vm::confirmExamSelection
                        )
                        AppScreen.MAIN -> {
                            ModalNavigationDrawer(
                                drawerState = drawerState,
                                drawerContent = {
                                    ModalDrawerSheet(
                                        modifier = Modifier.widthIn(max = 316.dp),
                                        drawerContainerColor = ObsidianSurface
                                    ) {
                                        val goalPct = if (stats.dailyGoalMinutes > 0) {
                                            ((stats.todayMinutes * 100) / stats.dailyGoalMinutes).coerceIn(0, 100)
                                        } else 0
                                        Column(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth()
                                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))
                                                .verticalScroll(rememberScrollState())
                                                .padding(horizontal = 14.dp, vertical = 14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            // Royal Minimal Navy & Gold Hero Profile Card
                                            Surface(
                                                shape = RoundedCornerShape(20.dp),
                                                color = ObsidianCard,
                                                border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.50f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        drawerScope.launch { drawerState.close() }
                                                        showProfileEditScreen = true
                                                    }
                                                    .testTag("drawer_profile_header_card")
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        val drawerPhoto = userPhotoUrl?.takeIf { it.isNotBlank() }
                                                        Box(
                                                            modifier = Modifier
                                                                .size(54.dp)
                                                                .clip(CircleShape)
                                                                .border(1.8.dp, SaffronGold, CircleShape)
                                                        ) {
                                                            if (drawerPhoto != null) {
                                                                SmartImage(
                                                                    model = drawerPhoto,
                                                                    contentDescription = "Student Avatar",
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier.fillMaxSize()
                                                                )
                                                            } else {
                                                                Image(
                                                                    painter = painterResource(R.drawable.img_student_avatar),
                                                                    contentDescription = "Student Avatar",
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier.fillMaxSize()
                                                                )
                                                            }
                                                        }
                                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            Text("SUPER RAS RAJASTHAN", fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = SaffronGold, letterSpacing = 0.8.sp)
                                                            Text(studentName, fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = ObsidianTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                                Text("ID: ${proController.studentRollId}", fontSize = 10.5.sp, color = WarmGold, fontWeight = FontWeight.SemiBold)
                                                                if (userDistrict.isNotBlank()) {
                                                                    Text("• $userDistrict", fontSize = 10.5.sp, color = ObsidianTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                                }
                                                            }
                                                        }
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = SaffronGold.copy(alpha = 0.14f),
                                                            modifier = Modifier.size(34.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Icon(Icons.Filled.Edit, contentDescription = "Edit Profile", tint = SaffronGold, modifier = Modifier.size(16.dp))
                                                            }
                                                        }
                                                    }

                                                    // 3-Stat Executive Strip (XP • Streak • Goal%)
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(ObsidianSurface)
                                                            .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                                                            .padding(vertical = 8.dp),
                                                        horizontalArrangement = Arrangement.SpaceEvenly
                                                    ) {
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            Text("${stats.xpPoints}", color = SaffronGold, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                                            Text("XP", color = ObsidianTextSecondary, fontSize = 9.5.sp)
                                                        }
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            Text("${stats.streakDays}d", color = EmeraldNeon, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                                            Text("Streak", color = ObsidianTextSecondary, fontSize = 9.5.sp)
                                                        }
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            Text("$goalPct%", color = ElectricCyan, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                                            Text("Goal", color = ObsidianTextSecondary, fontSize = 9.5.sp)
                                                        }
                                                    }

                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                            activeExams.take(2).forEach { e ->
                                                                Surface(
                                                                    shape = RoundedCornerShape(50),
                                                                    color = SaffronGold.copy(alpha = 0.14f),
                                                                    border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.3f))
                                                                ) {
                                                                    Text(e.shortBadge, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = WarmGold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                                                }
                                                            }
                                                        }
                                                        Text(
                                                            text = "Edit Profile ›",
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = ObsidianTextSecondary
                                                        )
                                                    }
                                                }
                                            }

                                            val dHome = uiOverrides.sidebarItem("home", "Home Dashboard", "home")
                                            val dBatches = uiOverrides.sidebarItem("batches", "Free Batches & Classes", "play")
                                            val dMains = uiOverrides.sidebarItem("mains_eval", "RAS Red-Pen Copy Checker", "edit_note")
                                            val dTrick = uiOverrides.sidebarItem("trick_maker", "AI Trick Maker", "brain")
                                            val dOmr = uiOverrides.sidebarItem("omr", "Pink OMR Studio (Live)", "grid")
                                            val dFlow = uiOverrides.sidebarItem("flowcharts", "156 Flowcharts & Short Notes", "tree")
                                            val dTools = uiOverrides.sidebarItem("smart_tools", "Smart Tools & 1v1 Battle", "spark")
                                            val dVault = uiOverrides.sidebarItem("vault", "E-Library & Saved Vault", "bookmarks")
                                            val dNotif = uiOverrides.sidebarItem("notifications", "Notifications", "bell")
                                            val dExams = uiOverrides.sidebarItem("exams", "Switch Streams", "tune")
                                            val dTheme = uiOverrides.sidebarItem("theme", "Theme", "theme")
                                            val dAffairs = uiOverrides.sidebarItem("affairs", "Daily Current Affairs", "news")
                                            val dTests = uiOverrides.sidebarItem("test_series", "Test Series", "quiz")
                                            val dLogout = uiOverrides.sidebarItem("logout", "Sign Out", "logout")

                                            val drawerColors = NavigationDrawerItemDefaults.colors(
                                                selectedContainerColor = SaffronGold.copy(alpha = 0.14f),
                                                unselectedContainerColor = Color.Transparent,
                                                selectedTextColor = WarmGold,
                                                unselectedTextColor = ObsidianTextPrimary
                                            )

                                            // GROUP: LEARN
                                            DrawerSectionHeader("LEARN")
                                            NavigationDrawerItem(
                                                label = { Text(dHome.label) },
                                                icon = { com.example.ui.components.SmartIconView(dHome.imageUrl, com.example.util.resolveAppIcon(dHome.iconKey, Icons.Filled.Home), null, SaffronGold, Modifier.size(20.dp)) },
                                                selected = selectedTab == MainTab.HOME && activeRoyalScreen == null,
                                                colors = drawerColors,
                                                onClick = { activeRoyalScreen = null; vm.selectTab(MainTab.HOME); drawerScope.launch { drawerState.close() } }
                                            )
                                            NavigationDrawerItem(
                                                label = { Text(dBatches.label) },
                                                icon = { com.example.ui.components.SmartIconView(dBatches.imageUrl, com.example.util.resolveAppIcon(dBatches.iconKey, Icons.Filled.PlayCircleFilled), null, EmeraldNeon, Modifier.size(20.dp)) },
                                                selected = selectedTab == MainTab.BATCHES,
                                                colors = drawerColors,
                                                onClick = { activeRoyalScreen = null; vm.selectTab(MainTab.BATCHES); drawerScope.launch { drawerState.close() } }
                                            )
                                            NavigationDrawerItem(
                                                label = { Text("Global Smart Search") },
                                                icon = { Icon(Icons.Filled.Search, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(20.dp)) },
                                                selected = activeRoyalScreen == "search",
                                                colors = drawerColors,
                                                onClick = { activeRoyalScreen = "search"; drawerScope.launch { drawerState.close() } },
                                                modifier = Modifier.testTag("drawer_global_search_btn")
                                            )
                                            NavigationDrawerItem(
                                                label = { Text(dFlow.label) },
                                                icon = { com.example.ui.components.SmartIconView(dFlow.imageUrl, com.example.util.resolveAppIcon(dFlow.iconKey, Icons.Filled.AccountTree), null, SaffronGold, Modifier.size(20.dp)) },
                                                selected = selectedTab == MainTab.TOOLS && !showSmartTools,
                                                colors = drawerColors,
                                                onClick = { activeRoyalScreen = null; showSmartTools = false; vm.selectTab(MainTab.TOOLS); drawerScope.launch { drawerState.close() } },
                                                modifier = Modifier.testTag("drawer_flowcharts_btn")
                                            )
                                            NavigationDrawerItem(
                                                label = { Text(dAffairs.label) },
                                                icon = { com.example.ui.components.SmartIconView(dAffairs.imageUrl, com.example.util.resolveAppIcon(dAffairs.iconKey, Icons.Filled.Newspaper), null, ElectricCyan, Modifier.size(20.dp)) },
                                                selected = showCurrentAffairsScreen,
                                                colors = drawerColors,
                                                onClick = { activeRoyalScreen = null; vm.setShowCurrentAffairs(true); drawerScope.launch { drawerState.close() } },
                                                modifier = Modifier.testTag("drawer_affairs_btn")
                                            )
                                            NavigationDrawerItem(
                                                label = { Text(dVault.label) },
                                                icon = { com.example.ui.components.SmartIconView(dVault.imageUrl, com.example.util.resolveAppIcon(dVault.iconKey, Icons.Filled.Bookmarks), null, ObsidianTextSecondary, Modifier.size(20.dp)) },
                                                selected = false,
                                                colors = drawerColors,
                                                onClick = { activeRoyalScreen = null; vm.setShowSavedVault(true); drawerScope.launch { drawerState.close() } }
                                            )

                                            // GROUP: PRACTICE & COMPETE
                                            DrawerSectionHeader("PRACTICE & COMPETE")
                                            NavigationDrawerItem(
                                                label = { Text(dTests.label) },
                                                icon = { com.example.ui.components.SmartIconView(dTests.imageUrl, com.example.util.resolveAppIcon(dTests.iconKey, Icons.Filled.Quiz), null, Color(0xFF8B5CF6), Modifier.size(20.dp)) },
                                                selected = selectedTab == MainTab.TESTS,
                                                colors = drawerColors,
                                                onClick = { activeRoyalScreen = null; vm.selectTab(MainTab.TESTS); drawerScope.launch { drawerState.close() } }
                                            )
                                            NavigationDrawerItem(
                                                label = { Text("Rajasthan Map Quiz") },
                                                icon = { Icon(Icons.Filled.Map, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(20.dp)) },
                                                selected = activeRoyalScreen == "map_quiz",
                                                colors = drawerColors,
                                                onClick = { activeRoyalScreen = "map_quiz"; drawerScope.launch { drawerState.close() } },
                                                modifier = Modifier.testTag("drawer_map_quiz_btn")
                                            )
                                            NavigationDrawerItem(
                                                label = { Text("Flashcard Deck (SRS)") },
                                                icon = { Icon(Icons.Filled.Style, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp)) },
                                                selected = activeRoyalScreen == "flashcards",
                                                colors = drawerColors,
                                                onClick = { activeRoyalScreen = "flashcards"; drawerScope.launch { drawerState.close() } },
                                                modifier = Modifier.testTag("drawer_flashcards_btn")
                                            )
                                            NavigationDrawerItem(
                                                label = { Text("Audio Revision Reader") },
                                                icon = { Icon(Icons.Filled.Headphones, contentDescription = null, tint = EmeraldNeon, modifier = Modifier.size(20.dp)) },
                                                selected = activeRoyalScreen == "audio_revision",
                                                colors = drawerColors,
                                                onClick = { activeRoyalScreen = "audio_revision"; drawerScope.launch { drawerState.close() } },
                                                modifier = Modifier.testTag("drawer_audio_rev_btn")
                                            )
                                            NavigationDrawerItem(
                                                label = { Text(dOmr.label) },
                                                icon = { com.example.ui.components.SmartIconView(dOmr.imageUrl, com.example.util.resolveAppIcon(dOmr.iconKey, Icons.Filled.GridOn), null, Color(0xFFEC4899), Modifier.size(20.dp)) },
                                                selected = false,
                                                colors = drawerColors,
                                                onClick = { activeRoyalScreen = null; vm.openOmrShortcut(); drawerScope.launch { drawerState.close() } }
                                            )
                                            NavigationDrawerItem(
                                                label = { Text(dMains.label) },
                                                icon = { com.example.ui.components.SmartIconView(dMains.imageUrl, com.example.util.resolveAppIcon(dMains.iconKey, Icons.Filled.EditNote), null, Color(0xFFDC2626), Modifier.size(20.dp)) },
                                                selected = false,
                                                colors = drawerColors,
                                                onClick = { activeRoyalScreen = null; vm.setShowMainsEval(true); drawerScope.launch { drawerState.close() } },
                                                modifier = Modifier.testTag("drawer_mains_eval_btn")
                                            )
                                            NavigationDrawerItem(
                                                label = { Text(dTrick.label) },
                                                icon = { com.example.ui.components.SmartIconView(dTrick.imageUrl, com.example.util.resolveAppIcon(dTrick.iconKey, Icons.Filled.Psychology), null, Color(0xFFEC4899), Modifier.size(20.dp)) },
                                                selected = selectedTab == MainTab.TOOLS && showSmartTools && toolDestination == ToolDestination.TRICK_MAKER,
                                                colors = drawerColors,
                                                onClick = {
                                                    activeRoyalScreen = null
                                                    showSmartTools = true
                                                    vm.openTool(ToolDestination.TRICK_MAKER)
                                                    drawerScope.launch { drawerState.close() }
                                                },
                                                modifier = Modifier.testTag("drawer_trick_maker_btn")
                                            )
                                            NavigationDrawerItem(
                                                label = { Text(dTools.label) },
                                                icon = { com.example.ui.components.SmartIconView(dTools.imageUrl, com.example.util.resolveAppIcon(dTools.iconKey, Icons.Filled.AutoAwesome), null, ElectricCyan, Modifier.size(20.dp)) },
                                                selected = selectedTab == MainTab.TOOLS && showSmartTools,
                                                colors = drawerColors,
                                                onClick = { activeRoyalScreen = null; showSmartTools = true; vm.selectTab(MainTab.TOOLS); drawerScope.launch { drawerState.close() } }
                                            )

                                            // GROUP: PRO & TRUST
                                            DrawerSectionHeader("PRO & TRUST")
                                            NavigationDrawerItem(
                                                label = { Text("Pro Coaching & Scholarship", fontWeight = FontWeight.Bold, color = SaffronGold) },
                                                icon = { Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(20.dp)) },
                                                selected = showProServicesHub,
                                                colors = drawerColors,
                                                onClick = {
                                                    activeRoyalScreen = null
                                                    activeProModule = null
                                                    showProServicesHub = true
                                                    drawerScope.launch { drawerState.close() }
                                                },
                                                modifier = Modifier.testTag("drawer_pro_suite_btn")
                                            )
                                            NavigationDrawerItem(
                                                label = { Text("Teacher Callback & Doubt") },
                                                icon = { Icon(Icons.Filled.SupportAgent, contentDescription = null, tint = WarmGold, modifier = Modifier.size(20.dp)) },
                                                selected = activeRoyalScreen == "callback",
                                                colors = drawerColors,
                                                onClick = { activeRoyalScreen = "callback"; drawerScope.launch { drawerState.close() } },
                                                modifier = Modifier.testTag("drawer_callback_btn")
                                            )
                                            NavigationDrawerItem(
                                                label = { Text("Privacy Policy & Terms") },
                                                icon = { Icon(Icons.Filled.PrivacyTip, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp)) },
                                                selected = false,
                                                colors = drawerColors,
                                                onClick = {
                                                    activeRoyalScreen = null
                                                    activeProModule = com.example.ui.screens.pro.ProModule.PRIVACY_TERMS
                                                    showProServicesHub = true
                                                    drawerScope.launch { drawerState.close() }
                                                },
                                                modifier = Modifier.testTag("drawer_privacy_btn")
                                            )

                                            if (vm.isRuntimeAdmin) {
                                                DrawerSectionHeader("ADMIN CONTROL")
                                                NavigationDrawerItem(
                                                    label = { Text("Admin CMS Panel", fontWeight = FontWeight.Bold, color = SaffronGold) },
                                                    icon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(20.dp)) },
                                                    selected = false,
                                                    colors = drawerColors,
                                                    onClick = { vm.setShowAdminPanel(true); drawerScope.launch { drawerState.close() } },
                                                    modifier = Modifier.testTag("drawer_admin_btn")
                                                )
                                                NavigationDrawerItem(
                                                    label = { Text("Gallery Video Trial (Admin)", fontWeight = FontWeight.SemiBold, color = ElectricCyan) },
                                                    icon = { Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp)) },
                                                    selected = showGalleryVideoTrial,
                                                    colors = drawerColors,
                                                    onClick = {
                                                        galleryOpenedFromAdminPanel = false
                                                        showGalleryVideoTrial = true
                                                        drawerScope.launch { drawerState.close() }
                                                    },
                                                    modifier = Modifier.testTag("drawer_gallery_video_trial_btn")
                                                )
                                            }

                                            // GROUP: ACCOUNT
                                            DrawerSectionHeader("ACCOUNT")
                                            NavigationDrawerItem(
                                                label = { Text("Edit My Profile") },
                                                icon = { Icon(Icons.Filled.ManageAccounts, contentDescription = null, tint = WarmGold, modifier = Modifier.size(20.dp)) },
                                                selected = false,
                                                colors = drawerColors,
                                                onClick = {
                                                    drawerScope.launch { drawerState.close() }
                                                    showProfileEditScreen = true
                                                },
                                                modifier = Modifier.testTag("drawer_edit_profile_btn")
                                            )
                                            NavigationDrawerItem(
                                                label = { Text("${dNotif.label} (${notifications.size})") },
                                                icon = { com.example.ui.components.SmartIconView(dNotif.imageUrl, com.example.util.resolveAppIcon(dNotif.iconKey, Icons.Filled.Notifications), null, ObsidianTextSecondary, Modifier.size(20.dp)) },
                                                selected = false,
                                                colors = drawerColors,
                                                onClick = { vm.setShowNotifications(true); drawerScope.launch { drawerState.close() } }
                                            )
                                            NavigationDrawerItem(
                                                label = { Text("${dExams.label} (${activeExams.size})") },
                                                icon = { com.example.ui.components.SmartIconView(dExams.imageUrl, com.example.util.resolveAppIcon(dExams.iconKey, Icons.Filled.Tune), null, ObsidianTextSecondary, Modifier.size(20.dp)) },
                                                selected = false,
                                                colors = drawerColors,
                                                onClick = { vm.openExamChoice(); drawerScope.launch { drawerState.close() } }
                                            )
                                            NavigationDrawerItem(
                                                label = { Text("${dTheme.label}: ${themeMode.label}") },
                                                icon = { com.example.ui.components.SmartIconView(dTheme.imageUrl, com.example.util.resolveAppIcon(dTheme.iconKey, Icons.Filled.Brightness6), null, SaffronGold, Modifier.size(20.dp)) },
                                                selected = false,
                                                colors = drawerColors,
                                                onClick = { vm.cycleThemeMode() }
                                            )

                                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = ObsidianBorder)

                                            NavigationDrawerItem(
                                                label = { Text(dLogout.label, color = RoseAlert, fontWeight = FontWeight.SemiBold) },
                                                icon = { com.example.ui.components.SmartIconView(dLogout.imageUrl, com.example.util.resolveAppIcon(dLogout.iconKey, Icons.Filled.Logout), null, RoseAlert, Modifier.size(20.dp)) },
                                                selected = false,
                                                colors = drawerColors,
                                                onClick = { drawerScope.launch { drawerState.close() }; onSignOut() },
                                                modifier = Modifier.testTag("drawer_logout_btn")
                                            )

                                            Spacer(modifier = Modifier.height(14.dp))
                                        }
                                    }
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                                ) {
                                    AnimatedContent(
                                        targetState = selectedTab,
                                        transitionSpec = {
                                            fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                                        },
                                        label = "tabTransition"
                                    ) { tab ->
                                        when (tab) {
                                            MainTab.HOME -> HomeDashboardScreen(
                                                userName = studentName,
                                                userDistrict = userDistrict,
                                                userPhotoUrl = userPhotoUrl,
                                                cloudSyncLabel = cloudSyncLabel,
                                                activeExam = activeExam,
                                                selectedExams = activeExams,
                                                notificationCount = notifications.size,
                                                stats = stats,
                                                themeMode = themeMode,
                                                liveLecture = lectures.firstOrNull { it.isLive } ?: lectures.firstOrNull(),
                                                rajasthanSlides = rajasthanSlides,
                                                rajVisualInsight = rajVisualInsight,
                                                rajVisualLoading = rajVisualLoading,
                                                rajVisualError = rajVisualError,
                                                currentAffairs = currentAffairs,
                                                isAdmin = vm.isRuntimeAdmin,
                                                homeConfig = homeConfig,
                                                onSaveHomeConfig = vm::saveHomeConfig,
                                                onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                                                onOpenProfileEdit = { showProfileEditScreen = true },
                                                onSwitchExam = vm::openExamChoice,
                                                onCycleTheme = vm::cycleThemeMode,
                                                onOpenNotifications = { vm.setShowNotifications(true) },
                                                onOpenVault = { vm.setShowSavedVault(true) },
                                                onOpenAdmin = { vm.setShowAdminPanel(true) },
                                                onLogout = onSignOut,
                                                onJoinLiveClass = vm::requestPlayLecture,
                                                onOpenMainsDialog = { vm.setShowMainsDialog(true) },
                                                onOpenMainsEval = { vm.setShowMainsEval(true) },
                                                onSelectRajTopic = vm::refreshRajVisualInsight,
                                                onRefreshRajVisual = vm::refreshRajVisualInsight,
                                                onToggleAffairBookmark = vm::toggleAffairBookmark,
                                                onNavigateTab = vm::selectTab,
                                                onNavigateTool = { dest ->
                                                    showSmartTools = true
                                                    vm.openTool(dest)
                                                },
                                                onOpenOmr = vm::openOmrShortcut,
                                                onOpenCurrentAffairs = { vm.setShowCurrentAffairs(true) },
                                                onOpenFlowcharts = {
                                                    showSmartTools = false
                                                    vm.selectTab(MainTab.TOOLS)
                                                },
                                                onOpenCustomizer = { showAppCustomizer = true },
                                                onOpenProServices = {
                                                    activeProModule = null
                                                    showProServicesHub = true
                                                },
                                                daysLeftToExam = daysLeftToExam,
                                                onOpenSearch = { activeRoyalScreen = "search" },
                                                onOpenMapQuiz = { activeRoyalScreen = "map_quiz" },
                                                onOpenFlashcards = { activeRoyalScreen = "flashcards" },
                                                onOpenAudioRevision = { activeRoyalScreen = "audio_revision" },
                                                onOpenCallback = { activeRoyalScreen = "callback" }
                                            )
                                            MainTab.BATCHES -> BatchesScreen(
                                                batches = batches,
                                                enrollments = enrollments,
                                                enrolledBatchIds = enrolledBatchIds,
                                                currentUid = currentUid,
                                                isAdmin = vm.isRuntimeAdmin,
                                                publicGroupMessages = publicGroupMessages,
                                                onSendPublicGroupMessage = vm::sendPublicGroupMessage,
                                                onTogglePublicGoodDoubt = vm::togglePublicGroupGoodDoubt,
                                                onDeletePublicGroupMessage = vm::deletePublicGroupMessage,
                                                onEnrollCourse = vm::enrollInCourse,
                                                onOpenCourseStudy = vm::openCourseStudy,
                                                onOpenAdminCms = { vm.setShowAdminPanel(true) },
                                                onSaveBatch = vm::adminSaveBatch,
                                                onDeleteBatch = vm::adminDeleteBatch,
                                                onSaveLecture = { l, addPdf -> vm.adminSaveLecture(l, alsoAddFreePdfToLibrary = addPdf) }
                                            )
                                            MainTab.TOOLS -> {
                                                if (!showSmartTools) {
                                                    FlowchartsStudioScreen(
                                                        isAdmin = vm.isRuntimeAdmin,
                                                        cloudFlowcharts = cloudFlowcharts,
                                                        readChartIds = flowchartReadIds,
                                                        bookmarkedChartIds = flowchartBookmarkedIds,
                                                        onToggleReadChart = vm::toggleFlowchartRead,
                                                        onToggleBookmarkChart = vm::toggleFlowchartBookmark,
                                                        onSaveFlowchart = vm::saveCloudFlowchart,
                                                        onDeleteFlowchart = vm::deleteCloudFlowchart,
                                                        onSwitchToTools = { showSmartTools = true },
                                                        onOpenCopyChecker = { vm.setShowMainsEval(true) },
                                                        onOpenTrickMaker = {
                                                            showSmartTools = true
                                                            vm.openTool(ToolDestination.TRICK_MAKER)
                                                        },
                                                        onShowToast = vm::showToast
                                                    )
                                                } else {
                                                    ToolsHubScreen(
                                                        destination = toolDestination,
                                                        vocabCards = vocabCards,
                                                        questions = questions,
                                                        customTrackItems = customTrackItems,
                                                        batches = batches,
                                                        lectures = lectures,
                                                        enrolledBatchIds = enrolledBatchIds,
                                                        customCourseLectureIds = customCourseLectureIds,
                                                        aiQuizState = aiQuizState,
                                                        aiTrickState = aiTrickState,
                                                        savedTricks = savedTricks,
                                                        activeExamTitle = activeExam.title,
                                                        battleSessionState = battleSessionState,
                                                        currentUid = currentUid,
                                                        onStartAiBattle = vm::startAiBattle,
                                                        onObserveLiveMatch = vm::observeLiveMatch,
                                                        onUpdateLiveMatchProgress = vm::updateLiveMatchProgress,
                                                        onSwitchBattleToComputer = vm::switchActiveBattleToComputer,
                                                        onResetBattleSession = vm::resetBattleSession,
                                                        onNavigate = vm::openTool,
                                                        onToggleVocabMastered = vm::toggleVocabMastered,
                                                        onToggleTrackItem = vm::toggleTrackItem,
                                                        onToggleEnrollBatch = vm::enrollInCourse,
                                                        onToggleCustomCourseLecture = vm::toggleCustomCourseLecture,
                                                        onPlayLecture = vm::requestPlayLecture,
                                                        onOpenCopyChecker = { vm.setShowMainsEval(true) },
                                                        onGenerateAiTricks = vm::generateAiTricks,
                                                        onSaveAiTrick = vm::saveTrickCard,
                                                        onDeleteSavedTrick = vm::deleteSavedTrick,
                                                        onRewardXp = vm::rewardXp,
                                                        onTriggerConfetti = vm::triggerConfetti,
                                                        onGenerateAiTest = vm::generateAiTest,
                                                        onSaveAiQuestions = vm::saveAiQuestionsToBank,
                                                        onLaunchAiTest = vm::launchQuizWithQuestions,
                                                        onBackToCharts = { showSmartTools = false }
                                                    )
                                                }
                                            }
                                            MainTab.LIBRARY -> LibraryScreen(
                                                pdfs = pdfLibrary,
                                                onDownloadPdf = vm::markPdfDownloaded,
                                                batches = batches,
                                                lectures = lectures,
                                                enrolledBatchIds = enrolledBatchIds,
                                                onSelectLecture = vm::requestPlayLecture,
                                                onOpenFlowcharts = {
                                                    showSmartTools = false
                                                    vm.selectTab(MainTab.TOOLS)
                                                }
                                            )
                                            MainTab.TESTS -> TestSeriesScreen(
                                                testSeriesList = testSeriesList,
                                                seriesTests = seriesTestsList,
                                                seriesQuestions = seriesQuestionsList,
                                                isAdmin = vm.isRuntimeAdmin,
                                                onStartTest = vm::openSeriesTestRunner,
                                                onOpenAdminTestSeries = { vm.setShowAdminPanel(true) }
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .navigationBarsPadding(),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        FloatingDoubtFab(
                                            onClick = { vm.setShowDoubtSheet(true) },
                                            modifier = Modifier.padding(end = 16.dp, bottom = 4.dp)
                                        )
                                        FloatingPillBottomNav(
                                            selectedTab = selectedTab,
                                            overrides = uiOverrides,
                                            onSelectTab = { tab ->
                                                if (tab == MainTab.TOOLS && selectedTab != MainTab.TOOLS) {
                                                    showSmartTools = false
                                                }
                                                vm.selectTab(tab)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        pendingLecture?.let { lec ->
            MultiPlayerSelectorModal(
                lecture = lec,
                onSelectEngine = vm::startLectureWithEngine,
                onOpenFullPdf = vm::openFullScreenPdf,
                onDismiss = vm::dismissPlayerSelector
            )
        }

        if (showDoubtSheet) {
            DoubtEngineSheet(
                uiState = doubtState,
                onAsk = vm::askAiDoubt,
                onReset = vm::resetDoubtState,
                onDismiss = { vm.setShowDoubtSheet(false) }
            )
        }

        if (showSavedVault) {
            SavedVaultSheet(
                savedAffairs = currentAffairs.filter { it.isBookmarked },
                bookmarkedQuestions = questions.filter { it.isBookmarked },
                mistakeQuestions = questions.filter { it.isMistake },
                onDismiss = { vm.setShowSavedVault(false) }
            )
        }

        if (showMainsDialog) {
            DailyMainsDialog(
                onSave = vm::saveMainsAnswer,
                onDismiss = { vm.setShowMainsDialog(false) }
            )
        }

        if (showNotifications) {
            NotificationsSheet(
                notifications = notifications,
                onDismiss = { vm.setShowNotifications(false) }
            )
        }

        StatusToastBanner(
            message = statusToast,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                .padding(top = 12.dp)
        )

        ConfettiOverlay(burstId = confettiBurstId)
    }
}

@Composable
private fun DrawerSectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 10.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.2.sp,
        color = SaffronGold.copy(alpha = 0.8f),
        modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 2.dp)
    )
}
