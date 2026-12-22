package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.LocalAccountManager
import com.example.core.LocalAccountState
import com.example.core.NetworkObserver
import com.example.core.configureAppCheck
import com.example.data.AiRepository
import com.example.data.HamrahKarDatabase
import com.example.data.HamrahKarRepository
import com.example.ui.HamrahKarViewModel
import com.example.ui.screens.ActivityLogsScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CorrespondenceScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LocalCredentialSetupScreen
import com.example.ui.screens.LocalLoginScreen
import com.example.ui.screens.MeetingsScreen
import com.example.ui.screens.MissionsScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OrganizationScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.HamrahKarTheme
import kotlinx.coroutines.launch

enum class AppRoute(val titleFa: String, val icon: ImageVector, val isPrimaryBottomTab: Boolean = false) {
    DASHBOARD("داشبورد", Icons.Rounded.Dashboard, true),
    MISSIONS("مأموریت‌ها", Icons.Rounded.RocketLaunch, true),
    CORRESPONDENCE("مکاتبات", Icons.Rounded.Mail, true),
    MEETINGS("جلسات", Icons.Rounded.Gavel, true),
    MORE("سایر", Icons.Rounded.Menu, true),
    ORGANIZATION("ساختار سازمانی", Icons.Rounded.AccountTree),
    CALENDAR("تقویم شمسی", Icons.Rounded.CalendarMonth),
    REPORTS("گزارش‌ها", Icons.Rounded.Assessment),
    NOTIFICATIONS("اعلان‌ها", Icons.Rounded.Menu),
    ACTIVITY_LOGS("تاریخچه فعالیت‌ها", Icons.Rounded.Menu),
    SETTINGS("تنظیمات سامانه", Icons.Rounded.Menu),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check for Firebase AI Logic before any UI/ViewModels
        configureAppCheck(this, intent)

        val accountManager = LocalAccountManager(applicationContext)
        // Count fresh app launches (skip configuration changes like rotation)
        if (savedInstanceState == null) {
            lifecycleScope.launch {
                accountManager.recordAppLaunch()
            }
        }

        enableEdgeToEdge()

        setContent {
            val accountState by accountManager.state.collectAsStateWithLifecycle(initialValue = LocalAccountState())
            var unlockedInSession by rememberSaveable { mutableStateOf(false) }
            var showSetupOverlay by rememberSaveable { mutableStateOf(false) }

            if (!accountState.loaded) {
                HamrahKarTheme(darkTheme = false) {
                    Box(modifier = Modifier.fillMaxSize())
                }
            } else if (accountState.credentialsConfigured && !unlockedInSession) {
                // Once username/password are set, require local login on launch / lock
                HamrahKarTheme(darkTheme = false) {
                    LocalLoginScreen(
                        accountState = accountState,
                        onVerifyLogin = { user, pass -> accountManager.verifyCredentials(user, pass) },
                        onUnlocked = { unlockedInSession = true },
                    )
                }
            } else if (accountState.mustSetupNow) {
                // Starting from the 2nd launch, enforce creating username & password before continuing
                HamrahKarTheme(darkTheme = false) {
                    LocalCredentialSetupScreen(
                        initialState = accountState,
                        mandatory = true,
                        onSaveCredentials = { user, name, phone, pass, confirm ->
                            accountManager.configureOrUpdateAccount(user, name, phone, pass, confirm)
                        },
                        onCompleted = { unlockedInSession = true },
                    )
                }
            } else if (showSetupOverlay) {
                HamrahKarTheme(darkTheme = false) {
                    BackHandler { showSetupOverlay = false }
                    LocalCredentialSetupScreen(
                        initialState = accountState,
                        mandatory = false,
                        onSaveCredentials = { user, name, phone, pass, confirm ->
                            accountManager.configureOrUpdateAccount(user, name, phone, pass, confirm)
                        },
                        onCompleted = {
                            unlockedInSession = true
                            showSetupOverlay = false
                        },
                        onDismiss = { showSetupOverlay = false },
                    )
                }
            } else {
                // Opens straight into Dashboard on first launch with zero Google Sign-In gate!
                HamrahKarAppContent(
                    accountState = accountState,
                    accountManager = accountManager,
                    onOpenCredentialSetup = { showSetupOverlay = true },
                    onLockApp = { unlockedInSession = false },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HamrahKarAppContent(
    accountState: LocalAccountState,
    accountManager: LocalAccountManager,
    onOpenCredentialSetup: () -> Unit,
    onLockApp: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val vm: HamrahKarViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val db = HamrahKarDatabase.getInstance(context.applicationContext)
                HamrahKarViewModel(
                    repository = HamrahKarRepository(
                        db = db,
                        actorNameProvider = {
                            accountState.displayName.ifBlank {
                                accountState.username.ifBlank { "مدیر سامانه" }
                            }
                        },
                    ),
                    aiRepository = AiRepository(),
                    networkObserver = NetworkObserver(context.applicationContext),
                )
            }
        },
    )

    val units by vm.units.collectAsStateWithLifecycle()
    val employees by vm.employees.collectAsStateWithLifecycle()
    val assignments by vm.assignments.collectAsStateWithLifecycle()
    val missions by vm.missions.collectAsStateWithLifecycle()
    val letters by vm.letters.collectAsStateWithLifecycle()
    val referrals by vm.referrals.collectAsStateWithLifecycle()
    val meetings by vm.meetings.collectAsStateWithLifecycle()
    val decisions by vm.decisions.collectAsStateWithLifecycle()
    val events by vm.events.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val activityLogs by vm.activityLogs.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    val seeding by vm.seedingInProgress.collectAsStateWithLifecycle()
    val syncError by vm.lastSyncError.collectAsStateWithLifecycle()
    val letterAiState by vm.letterAiState.collectAsStateWithLifecycle()
    val meetingAiState by vm.meetingAiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentRoute by remember { mutableStateOf(AppRoute.DASHBOARD) }

    LaunchedEffect(Unit) {
        vm.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    LaunchedEffect(syncError) {
        syncError?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearSyncError()
        }
    }

    if (currentRoute != AppRoute.DASHBOARD) {
        BackHandler {
            currentRoute = if (currentRoute.isPrimaryBottomTab) AppRoute.DASHBOARD else AppRoute.MORE
        }
    }

    val primaryTabs = remember { AppRoute.entries.filter { it.isPrimaryBottomTab } }
    val railTabs = remember {
        listOf(
            AppRoute.DASHBOARD,
            AppRoute.ORGANIZATION,
            AppRoute.MISSIONS,
            AppRoute.CORRESPONDENCE,
            AppRoute.MEETINGS,
            AppRoute.CALENDAR,
            AppRoute.REPORTS,
            AppRoute.MORE,
        )
    }

    val displayName = accountState.displayName.ifBlank { accountState.username.ifBlank { "مدیر محترم" } }

    HamrahKarTheme(darkTheme = settings.darkTheme) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    if (currentRoute != AppRoute.DASHBOARD) {
                        TopAppBar(
                            title = {
                                Text(
                                    text = currentRoute.titleFa,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                            navigationIcon = {
                                if (!currentRoute.isPrimaryBottomTab) {
                                    IconButton(onClick = { currentRoute = AppRoute.MORE }) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت")
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ),
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            primaryTabs.forEach { tab ->
                                val selected = currentRoute == tab || (!currentRoute.isPrimaryBottomTab && tab == AppRoute.MORE)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentRoute = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.titleFa) },
                                    label = { Text(tab.titleFa, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    ),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            Spacer(Modifier.height(12.dp))
                            railTabs.forEach { tab ->
                                NavigationRailItem(
                                    selected = currentRoute == tab,
                                    onClick = { currentRoute = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.titleFa) },
                                    label = { Text(tab.titleFa, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                        Spacer(Modifier.width(1.dp))
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        AnimatedContent(targetState = currentRoute, label = "route_switch") { route ->
                            when (route) {
                                AppRoute.DASHBOARD -> DashboardScreen(
                                    userDisplayName = displayName,
                                    isOnline = isOnline,
                                    seedingInProgress = seeding,
                                    units = units,
                                    employees = employees,
                                    missions = missions,
                                    letters = letters,
                                    referrals = referrals,
                                    decisions = decisions,
                                    notifications = notifications,
                                    activityLogs = activityLogs,
                                    settings = settings,
                                    showAccountSetupReminder = !accountState.credentialsConfigured,
                                    onSetupAccountClick = onOpenCredentialSetup,
                                    onSaveHiddenCards = { hidden -> vm.updateSettings(settings.copy(dashboardHiddenCards = hidden)) },
                                    onNavigateToOrg = { currentRoute = AppRoute.ORGANIZATION },
                                    onNavigateToMissions = { currentRoute = AppRoute.MISSIONS },
                                    onNavigateToCorrespondence = { currentRoute = AppRoute.CORRESPONDENCE },
                                    onNavigateToMeetings = { currentRoute = AppRoute.MEETINGS },
                                    onNavigateToCalendar = { currentRoute = AppRoute.CALENDAR },
                                    onNavigateToReports = { currentRoute = AppRoute.REPORTS },
                                    onNavigateToNotifications = { currentRoute = AppRoute.NOTIFICATIONS },
                                    onNavigateToActivityLogs = { currentRoute = AppRoute.ACTIVITY_LOGS },
                                    onSeedRetry = { vm.ensureInitialOrganizationSeeded() },
                                )

                                AppRoute.ORGANIZATION -> OrganizationScreen(
                                    units = units,
                                    employees = employees,
                                    assignments = assignments,
                                    missions = missions,
                                    onSaveUnit = { u, isNew -> vm.saveUnit(u, isNew) },
                                    onDeleteUnit = { vm.deleteUnit(it) },
                                    onSaveEmployee = { e, isNew -> vm.saveEmployee(e, isNew) },
                                    onDeleteEmployee = { vm.deleteEmployee(it) },
                                    onSaveAssignment = { a, isNew -> vm.saveAssignment(a, isNew) },
                                    onDeleteAssignment = { vm.deleteAssignment(it) },
                                )

                                AppRoute.MISSIONS -> MissionsScreen(
                                    missions = missions,
                                    units = units,
                                    employees = employees,
                                    letters = letters,
                                    decisions = decisions,
                                    onSaveMission = { m, isNew -> vm.saveMission(m, isNew) },
                                    onDeleteMission = { vm.deleteMission(it) },
                                )

                                AppRoute.CORRESPONDENCE -> CorrespondenceScreen(
                                    letters = letters,
                                    referrals = referrals,
                                    units = units,
                                    employees = employees,
                                    aiState = letterAiState,
                                    onAnalyzeLetter = { txt, bmp -> vm.analyzeLetterWithAi(txt, bmp) },
                                    onResetAi = { vm.resetLetterAiState() },
                                    onSaveLetter = { l, isNew -> vm.saveLetter(l, isNew) },
                                    onRegisterIndicator = { vm.registerIndicator(it) },
                                    onDeleteLetter = { vm.deleteLetter(it) },
                                    onCreateReferral = { vm.createReferral(it) },
                                    onUpdateReferral = { r, st, res -> vm.updateReferralStatus(r, st, res) },
                                )

                                AppRoute.MEETINGS -> MeetingsScreen(
                                    meetings = meetings,
                                    decisions = decisions,
                                    units = units,
                                    employees = employees,
                                    aiState = meetingAiState,
                                    onAnalyzeMeeting = { t, txt, bytes, mime -> vm.analyzeMeetingWithAi(t, txt, bytes, mime) },
                                    onResetAi = { vm.resetMeetingAiState() },
                                    onSaveMeeting = { m, isNew -> vm.saveMeeting(m, isNew) },
                                    onDeleteMeeting = { vm.deleteMeeting(it) },
                                    onSaveDecision = { d, isNew -> vm.saveDecision(d, isNew) },
                                    onDeleteDecision = { vm.deleteDecision(it) },
                                )

                                AppRoute.CALENDAR -> CalendarScreen(
                                    missions = missions,
                                    meetings = meetings,
                                    letters = letters,
                                    decisions = decisions,
                                    events = events,
                                    units = units,
                                    onSaveEvent = { vm.saveEvent(it) },
                                    onDeleteEvent = { vm.deleteEvent(it) },
                                )

                                AppRoute.REPORTS -> ReportsScreen(
                                    units = units,
                                    employees = employees,
                                    missions = missions,
                                    letters = letters,
                                    referrals = referrals,
                                    meetings = meetings,
                                    decisions = decisions,
                                    onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                )

                                AppRoute.MORE -> MoreHubScreen(
                                    accountState = accountState,
                                    unreadNotificationsCount = notifications.count { !it.read },
                                    onNavigateToOrg = { currentRoute = AppRoute.ORGANIZATION },
                                    onNavigateToCalendar = { currentRoute = AppRoute.CALENDAR },
                                    onNavigateToReports = { currentRoute = AppRoute.REPORTS },
                                    onNavigateToNotifications = { currentRoute = AppRoute.NOTIFICATIONS },
                                    onNavigateToActivityLogs = { currentRoute = AppRoute.ACTIVITY_LOGS },
                                    onNavigateToSettings = { currentRoute = AppRoute.SETTINGS },
                                    onOpenCredentialSetup = onOpenCredentialSetup,
                                    onLockApp = onLockApp,
                                )

                                AppRoute.NOTIFICATIONS -> NotificationsScreen(
                                    notifications = notifications,
                                    onMarkRead = { vm.markNotificationRead(it) },
                                    onMarkAllRead = { vm.markAllNotificationsRead() },
                                )

                                AppRoute.ACTIVITY_LOGS -> ActivityLogsScreen(logs = activityLogs)

                                AppRoute.SETTINGS -> SettingsScreen(
                                    settings = settings,
                                    accountState = accountState,
                                    onSaveSettings = { vm.updateSettings(it) },
                                    onOpenCredentialSetup = onOpenCredentialSetup,
                                    onToggleRequireSetup = { required ->
                                        scope.launch {
                                            accountManager.setRequireSetupNextLaunch(required)
                                            snackbarHostState.showSnackbar(
                                                if (required) "الزام تعیین نام کاربری و رمز عبور از ورود بعدی فعال شد."
                                                else "الزام خودکار غیرفعال شد.",
                                            )
                                        }
                                    },
                                    onLockApp = onLockApp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
