package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.feature.authentication.AuthScreen
import com.example.feature.backup.BackupExportScreen
import com.example.feature.dashboard.DashboardScreen
import com.example.feature.expenses.ExpensesScreen
import com.example.feature.groups.GroupOnboardingScreen
import com.example.feature.reports.ReportsScreen
import com.example.feature.sessions.ActiveSessionDetailScreen
import com.example.feature.sessions.SessionsScreen
import com.example.feature.sessions.StartSessionScreen
import com.example.feature.settings.AppearanceSettingsScreen
import com.example.feature.settings.AuditLogsScreen
import com.example.feature.settings.BusinessSettingsScreen
import com.example.feature.settings.PaymentQrScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.team.TeamScreen
import com.example.feature.toys.ToysScreen
import com.example.ui.MainViewModel
import com.example.ui.components.TimeUpAlarmBanner
import com.example.ui.theme.LocalIconScale
import com.example.ui.theme.MiniConstructionTheme

object AppRoutes {
    const val HOME = "home"
    const val SESSIONS = "sessions"
    const val TOYS = "toys"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"
    const val START_SESSION = "start_session"
    const val SESSION_DETAIL = "session_detail"
    const val EXPENSES = "expenses"
    const val TEAM = "team"
    const val BACKUP = "backup"
    const val BUSINESS_SETTINGS = "business_settings"
    const val AUDIT_LOGS = "audit_logs"
    const val APPEARANCE = "appearance"
    const val PAYMENT_QR = "payment_qr"
}

private data class TopTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

private val topTabs = listOf(
    TopTab(AppRoutes.HOME, "Home", Icons.Outlined.Dashboard, Icons.Filled.Dashboard),
    TopTab(AppRoutes.SESSIONS, "Sessions", Icons.Outlined.Timer, Icons.Filled.Timer),
    TopTab(AppRoutes.TOYS, "Toys", Icons.Outlined.DirectionsCar, Icons.Filled.DirectionsCar),
    TopTab(AppRoutes.REPORTS, "Reports", Icons.Outlined.BarChart, Icons.Filled.BarChart),
    TopTab(AppRoutes.SETTINGS, "Settings", Icons.Outlined.Settings, Icons.Filled.Settings)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            val state by vm.state.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDark = if (state.followSystemTheme) systemDark else state.darkTheme

            MiniConstructionTheme(
                darkTheme = useDark,
                palette = state.themePalette,
                fontFamily = state.fontFamily,
                fontScale = state.fontScale,
                iconScale = state.iconScale,
                iconStyle = state.iconStyle,
                emojiStyle = state.emojiStyle
            ) {
                MiniConstructionRoot(vm = vm, state = state, isDark = useDark)
            }
        }
    }
}

@Composable
private fun MiniConstructionRoot(
    vm: MainViewModel,
    state: com.example.ui.MainUiState,
    isDark: Boolean
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val showDualGlow = isDark && state.themePalette.isDualGradient
    val bgModifier = if (showDualGlow) {
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        state.themePalette.heroStart.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(180f, 120f),
                    radius = 900f
                )
            )
    } else {
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    }

    LaunchedEffect(state.errorMessage, state.infoMessage) {
        val msg = state.errorMessage ?: state.infoMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearMessages()
        }
    }

    if (!state.isInitialized) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (state.authSession == null) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(Modifier.padding(innerPadding).fillMaxSize()) {
                AuthScreen(
                    isSupabaseConfigured = state.isSupabaseConfigured,
                    isBusy = state.isBusy,
                    errorMessage = state.errorMessage,
                    infoMessage = state.infoMessage,
                    onSignIn = vm::signIn,
                    onSignUp = vm::signUp,
                    onResetPassword = vm::resetPassword
                )
            }
        }
        return
    }

    if (state.activeGroup == null) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(Modifier.padding(innerPadding).fillMaxSize()) {
                GroupOnboardingScreen(
                    userEmail = state.authSession.email,
                    isBusy = state.isBusy,
                    errorMessage = state.errorMessage,
                    onCreateGroup = vm::createGroup,
                    onJoinByCode = vm::joinGroupByInvite,
                    onSignOut = vm::signOut
                )
            }
        }
        return
    }

    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showChrome = currentRoute in topTabs.map { it.route }

    BoxWithConstraints(bgModifier) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = if (showDualGlow) Color.Transparent else MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(AppRoutes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    val navIconDp = (22f * LocalIconScale.current).dp
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.icon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(navIconDp)
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useRail) {
                    NavigationRail {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(AppRoutes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    val navIconDp = (22f * LocalIconScale.current).dp
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.icon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(navIconDp)
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    TimeUpAlarmBanner(
                        state = state,
                        onStopAlarm = vm::stopAlarm,
                        onExtend = vm::extendSession,
                        onPause = vm::pauseSession,
                        onOpenAndStop = { sid ->
                            navController.navigate("${AppRoutes.SESSION_DETAIL}/$sid") {
                                launchSingleTop = true
                            }
                        }
                    )
                    NavHost(
                        navController = navController,
                        startDestination = AppRoutes.HOME,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                    composable(AppRoutes.HOME) {
                        DashboardScreen(
                            state = state,
                            onRefresh = vm::syncNow,
                            onStartSession = { toy ->
                                val q = if (toy != null) "?toyId=${toy.id}" else ""
                                navController.navigate("${AppRoutes.START_SESSION}$q")
                            },
                            onOpenSession = { sid ->
                                navController.navigate("${AppRoutes.SESSION_DETAIL}/$sid")
                            },
                            onOpenToys = { navController.navigate(AppRoutes.TOYS) },
                            onRetryDrafts = { state.drafts.forEach { vm.retryDraft(it) } },
                            onExtendSession = vm::extendSession,
                            onOpenPaymentQrSettings = { navController.navigate(AppRoutes.PAYMENT_QR) }
                        )
                    }
                    composable(AppRoutes.SESSIONS) {
                        SessionsScreen(
                            state = state,
                            onStartSession = { navController.navigate(AppRoutes.START_SESSION) },
                            onOpenSession = { sid -> navController.navigate("${AppRoutes.SESSION_DETAIL}/$sid") },
                            onPause = vm::pauseSession,
                            onResume = vm::resumeSession,
                            onWaiveBalance = vm::waiveSessionBalance,
                            onOpenPaymentQrSettings = { navController.navigate(AppRoutes.PAYMENT_QR) }
                        )
                    }
                    composable(AppRoutes.TOYS) {
                        ToysScreen(
                            state = state,
                            onSaveToy = { toy, isNew -> vm.saveToy(toy, isNew) },
                            onUpdateStatus = vm::updateToyStatus,
                            onStartSession = { toy -> navController.navigate("${AppRoutes.START_SESSION}?toyId=${toy.id}") }
                        )
                    }
                    composable(AppRoutes.REPORTS) {
                        ReportsScreen(
                            state = state,
                            onSelectPeriod = vm::setReportPeriod,
                            onSelectCustomRange = vm::setCustomDateRange,
                            onOpenSession = { sid -> navController.navigate("${AppRoutes.SESSION_DETAIL}/$sid") },
                            onExportCsv = vm::exportCsv,
                            onExportExcel = vm::exportExcel
                        )
                    }
                    composable(AppRoutes.SETTINGS) {
                        SettingsScreen(
                            state = state,
                            onOpenExpenses = { navController.navigate(AppRoutes.EXPENSES) },
                            onOpenTeam = { navController.navigate(AppRoutes.TEAM) },
                            onOpenBackup = { navController.navigate(AppRoutes.BACKUP) },
                            onOpenBusinessSettings = { navController.navigate(AppRoutes.BUSINESS_SETTINGS) },
                            onOpenAuditLogs = { navController.navigate(AppRoutes.AUDIT_LOGS) },
                            onOpenAppearance = { navController.navigate(AppRoutes.APPEARANCE) },
                            onOpenPaymentQr = { navController.navigate(AppRoutes.PAYMENT_QR) },
                            onSelectGroup = vm::selectGroup,
                            onSetPwaUrl = vm::setPwaUrl,
                            onSignOut = vm::signOut
                        )
                    }
                    composable(AppRoutes.PAYMENT_QR) {
                        PaymentQrScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onSaveQr = { url, upi, label -> vm.updatePaymentQr(url, upi, label) },
                            onTestAlarm = vm::testTimeUpAlarm,
                            onStopAlarm = { vm.stopAlarm(null) },
                            onUpdateAlarmPrefs = vm::updateAlarmPreferences,
                            onPreviewAlarmTone = vm::previewAlarmTone
                        )
                    }
                    composable(AppRoutes.APPEARANCE) {
                        AppearanceSettingsScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onSetTheme = vm::setTheme,
                            onSetThemePalette = vm::setThemePalette,
                            onSetFontFamily = vm::setFontFamily,
                            onSetFontScale = vm::setFontScale,
                            onSetIconScale = vm::setIconScale,
                            onSetIconStyle = vm::setIconStyle,
                            onSetEmojiStyle = vm::setEmojiStyle,
                            onResetAppearance = vm::resetAppearance
                        )
                    }
                    composable(
                        route = "${AppRoutes.START_SESSION}?toyId={toyId}",
                        arguments = listOf(navArgument("toyId") { type = NavType.StringType; nullable = true; defaultValue = null })
                    ) { entry ->
                        StartSessionScreen(
                            state = state,
                            preselectedToyId = entry.arguments?.getString("toyId"),
                            onBack = { navController.popBackStack() },
                            onStart = { toyId, name, phone, planned, adv, method ->
                                vm.startSession(toyId, name, phone, planned, adv, method) { created ->
                                    navController.navigate("${AppRoutes.SESSION_DETAIL}/${created.id}") {
                                        popUpTo(AppRoutes.HOME)
                                    }
                                }
                            },
                            onOpenPaymentQrSettings = { navController.navigate(AppRoutes.PAYMENT_QR) }
                        )
                    }
                    composable(
                        route = "${AppRoutes.SESSION_DETAIL}/{sessionId}",
                        arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
                    ) { entry ->
                        val sid = entry.arguments?.getString("sessionId").orEmpty()
                        ActiveSessionDetailScreen(
                            state = state,
                            sessionId = sid,
                            onBack = { navController.popBackStack() },
                            onLoadEvents = vm::loadSessionEvents,
                            onPause = vm::pauseSession,
                            onResume = vm::resumeSession,
                            onExtend = vm::extendSession,
                            onStop = vm::stopSession,
                            onStopWithPayment = vm::stopSessionWithPayment,
                            onRecordPayment = vm::recordPayment,
                            onRecordRefund = vm::recordRefund,
                            onUpdateDetails = vm::updateSessionDetails,
                            onAdminUpdateClosedSession = vm::adminUpdateClosedSession,
                            onAdminUpdatePayment = vm::adminUpdatePayment,
                            onAdminDeletePayment = vm::adminDeletePayment,
                            onWaiveBalance = vm::waiveSessionBalance,
                            onOpenPaymentQrSettings = { navController.navigate(AppRoutes.PAYMENT_QR) },
                            onStopAlarm = { sid -> vm.stopAlarm(sid) }
                        )
                    }
                    composable(AppRoutes.EXPENSES) {
                        ExpensesScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onAddExpense = vm::addExpense,
                            onRetryDraft = vm::retryDraft,
                            onDeleteDraft = vm::deleteDraft
                        )
                    }
                    composable(AppRoutes.TEAM) {
                        TeamScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onRefreshTeam = vm::refreshTeam,
                            onEnsureInvite = vm::ensureGroupInvite,
                            onUpdateRole = vm::updateMemberRole,
                            onUpdateDisplayName = vm::updateMemberDisplayName
                        )
                    }
                    composable(AppRoutes.BACKUP) {
                        BackupExportScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onExportCsv = vm::exportCsv,
                            onExportExcel = vm::exportExcel,
                            onSetSchedule = vm::setBackupSchedule
                        )
                    }
                    composable(AppRoutes.BUSINESS_SETTINGS) {
                        BusinessSettingsScreen(
                            settings = state.settings,
                            onBack = { navController.popBackStack() },
                            onSave = vm::updateBusinessSettings
                        )
                    }
                    composable(AppRoutes.AUDIT_LOGS) {
                        AuditLogsScreen(state = state, onBack = { navController.popBackStack() })
                    }
                    }
                }
            }
        }
    }
}
