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
    private var incomingRefCodeState by mutableStateOf("")

    private fun extractRefCode(intent: android.content.Intent?): String {
        val raw = intent?.data?.getQueryParameter("ref").orEmpty()
        return raw.replace(Regex("[^a-zA-Z0-9_-]"), "").uppercase().take(24)
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val ref = extractRefCode(intent)
        if (ref.isNotBlank()) {
            incomingRefCodeState = ref
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase calls
        runCatching { configureAppCheck(this, intent) }
        incomingRefCodeState = extractRefCode(intent)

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
                    AppNavigationRoot(themePrefs = themePrefs, incomingRefCode = incomingRefCodeState)
                }
            }
        }
    }
}

@Composable
private fun AppNavigationRoot(themePrefs: ThemePreferences, incomingRefCode: String = "") {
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
                    incomingRefCode = incomingRefCode,
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedSuperEduHost(
    user: FirebaseUser,
    themePrefs: ThemePreferences,
    incomingRefCode: String = "",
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
        incomingRefCode = incomingRefCode,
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
    incomingRefCode: String = "",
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
    var showScholarshipScreen by rememberSaveable { mutableStateOf(false) }
    var showProfileStatsScreen by rememberSaveable { mutableStateOf(false) }
    var showReferScreen by rememberSaveable { mutableStateOf(false) }
    var showPrivacyScreen by rememberSaveable { mutableStateOf(false) }
    val proContext = LocalContext.current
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
    val paymentController = remember(currentUid, vm.isRuntimeAdmin) {
        com.example.viewmodel.UniversalPaymentController(
            context = proContext.applicationContext,
            currentUid = currentUid,
            isAdmin = vm.isRuntimeAdmin,
            onToast = { msg -> vm.showToast(msg) }
        )
    }
    DisposableEffect(paymentController) {
        onDispose { paymentController.dispose() }
    }
    val paymentConfig by paymentController.config.collectAsStateWithLifecycle()
    val paymentOrders by paymentController.orders.collectAsStateWithLifecycle()
    val paymentBusy by paymentController.busy.collectAsStateWithLifecycle()
    var activePaymentRequest by remember { mutableStateOf<com.example.data.cloud.PaymentRequest?>(null) }
    LaunchedEffect(paymentOrders, batches, currentUid, enrolledBatchIds) {
        if (currentUid.isBlank()) return@LaunchedEffect
        val approvedKeys = paymentOrders
            .filter { it.studentUid == currentUid && it.itemType == "BATCH" && it.status == "APPROVED" }
            .map { it.itemKey }
            .toSet()
        if (approvedKeys.isEmpty()) return@LaunchedEffect
        batches.forEach { batch ->
            val key = com.example.data.cloud.PaymentConfig.keyForBatch(batch.cloudId, batch.id)
            if (key in approvedKeys && batch.id !in enrolledBatchIds) {
                vm.enrollInCourse(batch)
            }
        }
    }
    val schExams by trustController.exams.collectAsStateWithLifecycle()
    val schRegs by trustController.registrations.collectAsStateWithLifecycle()
    val schAttempts by trustController.attempts.collectAsStateWithLifecycle()
    val trustBusy by trustController.busy.collectAsStateWithLifecycle()
    val officialChannels by trustController.officialChannels.collectAsStateWithLifecycle()
    val personalNotifications by trustController.personalNotifications.collectAsStateWithLifecycle()
    val communityCfg by trustController.community.collectAsStateWithLifecycle()
    val myReferralClaim by trustController.myReferralClaim.collectAsStateWithLifecycle()
    val battleSessionState by vm.battleSessionState.collectAsStateWithLifecycle()

    LaunchedEffect(incomingRefCode) {
        if (incomingRefCode.isNotBlank() && myReferralClaim == null) {
            vm.showToast("Invite code $incomingRefCode ready! Refer & Earn mein +100 XP claim karein.")
        }
    }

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
    BackHandler(enabled = drawerState.isOpen && !showAdminPanel && !showScholarshipScreen && !showProfileStatsScreen && !showReferScreen && !showPrivacyScreen && !showProfileEditScreen && !showGalleryVideoTrial && activeFullScreenPdf == null && activeLecture == null && activeCourseStudy == null && activeSeriesTestRunner == null && !showCurrentAffairsScreen) {
        drawerScope.launch { drawerState.close() }
    }
    BackHandler(enabled = !drawerState.isOpen && currentScreen == AppScreen.MAIN && selectedTab != MainTab.HOME && !showAdminPanel && !showScholarshipScreen && !showProfileStatsScreen && !showReferScreen && !showPrivacyScreen && !showProfileEditScreen && !showGalleryVideoTrial && activeFullScreenPdf == null && activeLecture == null && activeCourseStudy == null && activeSeriesTestRunner == null && !showCurrentAffairsScreen && !showPinkOmrPage && !showMainsEvalScreen) {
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
            showScholarshipScreen -> {
                com.example.ui.screens.pro.ScholarshipExamHubScreen(
                    exams = schExams,
                    registrations = schRegs,
                    attempts = schAttempts,
                    batches = batches,
                    currentUid = currentUid,
                    defaultName = studentName,
                    defaultDistrict = userDistrict,
                    defaultMobile = userMobile,
                    busy = trustBusy,
                    onSubmitRegistration = trustController::submitRegistration,
                    onSubmitAttempt = trustController::submitScholarshipAttempt,
                    onClaimFreeCourses = trustController::claimFreeCourses,
                    onEnrollBatchById = { batchKey ->
                        val match = batches.firstOrNull { it.cloudId == batchKey || it.id.toString() == batchKey }
                        if (match != null) vm.enrollInCourse(match)
                    },
                    onToast = vm::showToast,
                    onBack = { showScholarshipScreen = false },
                    fallbackUpiId = paymentConfig.upiId,
                    fallbackPayeeName = paymentConfig.payeeName,
                    fallbackUpiQrDataUrl = paymentConfig.upiQrDataUrl
                )
            }
            showProfileStatsScreen -> {
                ProfileStatsScreen(
                    studentName = studentName,
                    userDistrict = userDistrict,
                    userEmail = userEmail,
                    userMobile = userMobile,
                    userPhotoUrl = userPhotoUrl,
                    stats = stats,
                    myRegistrations = schRegs.filter { it.studentUid == currentUid },
                    personalAlerts = personalNotifications,
                    onEditProfile = {
                        showProfileStatsScreen = false
                        showProfileEditScreen = true
                    },
                    onOpenScholarship = {
                        showProfileStatsScreen = false
                        showScholarshipScreen = true
                    },
                    onOpenReferAndEarn = {
                        showProfileStatsScreen = false
                        showReferScreen = true
                    },
                    onBack = { showProfileStatsScreen = false }
                )
            }
            showReferScreen -> {
                ReferAndEarnScreen(
                    studentName = studentName,
                    myReferralCode = trustController.myReferralCode,
                    websiteUrl = communityCfg.websiteUrl,
                    myClaim = myReferralClaim,
                    prefilledFriendCode = incomingRefCode,
                    busy = trustBusy,
                    onClaimCode = { code ->
                        trustController.claimReferralCode(code) { vm.triggerConfetti() }
                    },
                    onToast = vm::showToast,
                    onBack = { showReferScreen = false }
                )
            }
            showPrivacyScreen -> {
                com.example.ui.screens.pro.PrivacyAndTermsScreen(
                    supportEmail = communityCfg.supportEmail,
                    websiteUrl = communityCfg.websiteUrl,
                    onBack = { showPrivacyScreen = false }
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
                    proController = null,
                    trustController = trustController,
                    paymentController = paymentController,
                    pdfs = pdfLibrary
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
                                            // Vibrant Colorful Hero Profile Card
                                            Surface(
                                                shape = RoundedCornerShape(22.dp),
                                                color = Color.Transparent,
                                                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.28f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        drawerScope.launch { drawerState.close() }
                                                        showProfileStatsScreen = true
                                                    }
                                                    .testTag("drawer_profile_header_card")
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(
                                                            Brush.linearGradient(
                                                                listOf(Color(0xFF6D28D9), Color(0xFFDB2777), Color(0xFFEA580C))
                                                            )
                                                        )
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
                                                                .border(2.dp, Color.White, CircleShape)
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
                                                            Text("Super RAS Rajasthan", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFDE68A), letterSpacing = 0.6.sp)
                                                            Text(studentName, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            if (userDistrict.isNotBlank()) {
                                                                Text("📍 $userDistrict", fontSize = 10.5.sp, color = Color.White.copy(alpha = 0.9f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            }
                                                        }
                                                    }

                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(Color.Black.copy(alpha = 0.25f))
                                                            .padding(vertical = 7.dp),
                                                        horizontalArrangement = Arrangement.SpaceEvenly
                                                    ) {
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            Text("${stats.xpPoints}", color = Color(0xFFFDE68A), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                                            Text("XP", color = Color.White.copy(alpha = 0.85f), fontSize = 9.5.sp)
                                                        }
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            Text("${stats.streakDays}d", color = Color(0xFF6EE7B7), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                                            Text("Streak", color = Color.White.copy(alpha = 0.85f), fontSize = 9.5.sp)
                                                        }
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            Text("$goalPct%", color = Color(0xFF7DD3FC), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                                            Text("Goal", color = Color.White.copy(alpha = 0.85f), fontSize = 9.5.sp)
                                                        }
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(6.dp))
                                            DrawerSectionHeader("मेनू (रंगीन व क्लीन)")

                                            ColorfulDrawerItem(
                                                title = "मेरी प्रोफाइल व XP प्रगति",
                                                subtitle = "स्ट्रीक, डेली गोल व आवेदन नंबर",
                                                icon = Icons.Filled.AccountCircle,
                                                colorA = Color(0xFF7C3AED),
                                                colorB = Color(0xFFEC4899),
                                                tag = "drawer_profile_stats_btn"
                                            ) {
                                                drawerScope.launch { drawerState.close() }
                                                showProfileStatsScreen = true
                                            }
                                            ColorfulDrawerItem(
                                                title = "स्कॉलरशिप परीक्षा पोर्टल",
                                                subtitle = "फॉर्म • एडमिट कार्ड • टेस्ट • रिजल्ट",
                                                icon = Icons.Filled.WorkspacePremium,
                                                colorA = Color(0xFFEA580C),
                                                colorB = Color(0xFFF59E0B),
                                                tag = "drawer_scholarship_btn"
                                            ) {
                                                drawerScope.launch { drawerState.close() }
                                                showScholarshipScreen = true
                                            }
                                            ColorfulDrawerItem(
                                                title = "Refer & Earn (+100 XP)",
                                                subtitle = "Invite poster share karein",
                                                icon = Icons.Filled.CardGiftcard,
                                                colorA = Color(0xFFDB2777),
                                                colorB = Color(0xFF7C3AED),
                                                tag = "drawer_refer_earn_btn"
                                            ) {
                                                drawerScope.launch { drawerState.close() }
                                                showReferScreen = true
                                            }
                                            ColorfulDrawerItem(
                                                title = "सूचनाएं (${notifications.size + personalNotifications.size})",
                                                subtitle = "ब्रॉडकास्ट व पर्सनल अलर्ट",
                                                icon = Icons.Filled.NotificationsActive,
                                                colorA = Color(0xFF0284C7),
                                                colorB = Color(0xFF06B6D4),
                                                tag = "drawer_notifications_btn"
                                            ) {
                                                drawerScope.launch { drawerState.close() }
                                                vm.setShowNotifications(true)
                                            }
                                            ColorfulDrawerItem(
                                                title = "Saved Vault",
                                                subtitle = "बुकमार्क व गलत प्रश्न संग्रह",
                                                icon = Icons.Filled.Bookmarks,
                                                colorA = Color(0xFF059669),
                                                colorB = Color(0xFF14B8A6),
                                                tag = "drawer_vault_btn"
                                            ) {
                                                drawerScope.launch { drawerState.close() }
                                                vm.setShowSavedVault(true)
                                            }
                                            ColorfulDrawerItem(
                                                title = "एग्ज़ाम स्ट्रीम बदलें (${activeExams.size})",
                                                subtitle = activeExams.joinToString { it.shortBadge },
                                                icon = Icons.Filled.Tune,
                                                colorA = Color(0xFF4F46E5),
                                                colorB = Color(0xFF7C3AED),
                                                tag = "drawer_streams_btn"
                                            ) {
                                                drawerScope.launch { drawerState.close() }
                                                vm.openExamChoice()
                                            }
                                            ColorfulDrawerItem(
                                                title = "थीम मोड: ${themeMode.label}",
                                                subtitle = "डार्क / लाइट / सिस्टम बदलें",
                                                icon = Icons.Filled.Brightness6,
                                                colorA = Color(0xFFD97706),
                                                colorB = Color(0xFFB45309),
                                                tag = "drawer_theme_btn"
                                            ) {
                                                vm.cycleThemeMode()
                                            }
                                            ColorfulDrawerItem(
                                                title = "प्राइवेसी पॉलिसी व नियम",
                                                subtitle = "सुरक्षा, डेटा नीति व डिस्क्लोज़र",
                                                icon = Icons.Filled.PrivacyTip,
                                                colorA = Color(0xFF0D9488),
                                                colorB = Color(0xFF0284C7),
                                                tag = "drawer_privacy_btn"
                                            ) {
                                                drawerScope.launch { drawerState.close() }
                                                showPrivacyScreen = true
                                            }

                                            if (vm.isRuntimeAdmin) {
                                                DrawerSectionHeader("एडमिन कंट्रोल")
                                                ColorfulDrawerItem(
                                                    title = "Admin CMS Panel",
                                                    subtitle = "कोर्स, स्कॉलरशिप व चैनल प्रबंधन",
                                                    icon = Icons.Filled.AdminPanelSettings,
                                                    colorA = Color(0xFFB91C1C),
                                                    colorB = Color(0xFFEA580C),
                                                    tag = "drawer_admin_btn"
                                                ) {
                                                    drawerScope.launch { drawerState.close() }
                                                    vm.setShowAdminPanel(true)
                                                }
                                                ColorfulDrawerItem(
                                                    title = "Gallery Video Trial",
                                                    subtitle = "एडमिन वीडियो अपलोड प्रीव्यू",
                                                    icon = Icons.Filled.VideoLibrary,
                                                    colorA = Color(0xFF1D4ED8),
                                                    colorB = Color(0xFF06B6D4),
                                                    tag = "drawer_gallery_video_trial_btn"
                                                ) {
                                                    galleryOpenedFromAdminPanel = false
                                                    showGalleryVideoTrial = true
                                                    drawerScope.launch { drawerState.close() }
                                                }
                                            }

                                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = ObsidianBorder)

                                            ColorfulDrawerItem(
                                                title = "Sign Out",
                                                subtitle = "सुरक्षित लॉग आउट करें",
                                                icon = Icons.Filled.Logout,
                                                colorA = Color(0xFFBE123C),
                                                colorB = Color(0xFF9F1239),
                                                tag = "drawer_logout_btn"
                                            ) {
                                                drawerScope.launch { drawerState.close() }
                                                onSignOut()
                                            }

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
                                                onOpenScholarship = { showScholarshipScreen = true },
                                                officialChannels = officialChannels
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
                                                onSaveLecture = { l, addPdf -> vm.adminSaveLecture(l, alsoAddFreePdfToLibrary = addPdf) },
                                                paymentConfig = paymentConfig,
                                                paymentOrders = paymentOrders,
                                                onRequestPayment = { req -> activePaymentRequest = req },
                                                onSaveBatchPrice = { b, price ->
                                                    val key = com.example.data.cloud.PaymentConfig.keyForBatch(b.cloudId, b.id)
                                                    paymentController.updateItemPrice(key, price)
                                                }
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
                                                },
                                                currentUid = currentUid,
                                                isAdmin = vm.isRuntimeAdmin,
                                                paymentConfig = paymentConfig,
                                                paymentOrders = paymentOrders,
                                                onRequestPayment = { req -> activePaymentRequest = req }
                                            )
                                            MainTab.TESTS -> TestSeriesScreen(
                                                testSeriesList = testSeriesList,
                                                seriesTests = seriesTestsList,
                                                seriesQuestions = seriesQuestionsList,
                                                isAdmin = vm.isRuntimeAdmin,
                                                onStartTest = vm::openSeriesTestRunner,
                                                onOpenAdminTestSeries = { vm.setShowAdminPanel(true) },
                                                currentUid = currentUid,
                                                paymentConfig = paymentConfig,
                                                paymentOrders = paymentOrders,
                                                onRequestPayment = { req -> activePaymentRequest = req }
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

        activePaymentRequest?.let { req ->
            val existing = paymentOrders.firstOrNull {
                it.itemKey == req.itemKey && (currentUid.isBlank() || it.studentUid == currentUid)
            }
            com.example.ui.components.UniversalPaymentDialog(
                request = req,
                config = paymentConfig,
                existingOrder = existing,
                busy = paymentBusy,
                onSubmitPayment = { utr, shot ->
                    paymentController.submitOrder(
                        studentName = studentName,
                        studentMobile = userMobile,
                        itemType = req.itemType,
                        itemKey = req.itemKey,
                        itemTitle = req.itemTitle,
                        amountInr = req.amountInr,
                        utrRef = utr,
                        screenshotDataUrl = shot,
                        onDone = { activePaymentRequest = null }
                    )
                },
                onToast = vm::showToast,
                onDismiss = { activePaymentRequest = null }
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
        fontSize = 10.5.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.1.sp,
        color = SaffronGold.copy(alpha = 0.9f),
        modifier = Modifier.padding(start = 8.dp, top = 10.dp, bottom = 4.dp)
    )
}

@Composable
private fun ColorfulDrawerItem(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    colorA: Color,
    colorB: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(colorA, colorB)))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(21.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = Color.White.copy(alpha = 0.88f), fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
        }
    }
}
