package com.example.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.provider.OpenableColumns
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Class
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.FeeRecordEntity
import com.example.data.GoogleAuthHelper
import com.example.data.GoogleAuthOutcome
import com.example.data.GoogleTokenHolder
import com.example.data.StudentEntity
import com.example.data.XlsxHelper
import com.example.ui.components.AddFeeOrFineDialog
import com.example.ui.components.AddStudentDialog
import com.example.ui.components.AdminUpdateBanner
import com.example.ui.components.BulkAddStudentsDialog
import com.example.ui.components.ColumnMappingDialog
import com.example.ui.components.DataHubDialog
import com.example.ui.components.EditFeeRecordDialog
import com.example.ui.components.EditStudentDialog
import com.example.ui.components.ForceUpdateBlockingDialog
import com.example.ui.components.InstitutionLogoImage
import com.example.ui.components.RecordPaymentDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.components.WhatsAppSendQueueDialog
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ClassesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.OverdueScreen
import com.example.ui.theme.LocalLedgerPalette
import kotlinx.coroutines.launch

@Composable
fun FeeLedgerApp(
    viewModel: FeeLedgerViewModel,
    isPlayUpdateDownloaded: Boolean = false,
    onRestartForPlayUpdate: () -> Unit = {}
) {
    val context = LocalContext.current
    val palette = LocalLedgerPalette.current

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val drilldown by viewModel.drilldown.collectAsStateWithLifecycle()
    val dashboardSearch by viewModel.dashboardSearch.collectAsStateWithLifecycle()
    val ledgerSearch by viewModel.ledgerSearch.collectAsStateWithLifecycle()
    val ledgerClassFilter by viewModel.ledgerClassFilter.collectAsStateWithLifecycle()
    val ledgerBucketFilter by viewModel.ledgerBucketFilter.collectAsStateWithLifecycle()
    val showOnlyCheckedOverdue by viewModel.showOnlyCheckedOverdue.collectAsStateWithLifecycle()
    val overdueClassFilter by viewModel.overdueClassFilter.collectAsStateWithLifecycle()
    val sendQueue by viewModel.sendQueue.collectAsStateWithLifecycle()
    val pendingRawSheet by viewModel.pendingRawSheet.collectAsStateWithLifecycle()
    val isFetchingSheet by viewModel.isFetchingSheet.collectAsStateWithLifecycle()
    val recoveryInstitution by viewModel.recoveryInstitution.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val authSuccess by viewModel.authSuccess.collectAsStateWithLifecycle()
    val isGoogleAuthBusy by viewModel.isGoogleAuthBusy.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    // Dialog states
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showDataHubDialog by remember { mutableStateOf(false) }
    var showAddStudentDialog by remember { mutableStateOf(false) }
    var studentPresetClass by remember { mutableStateOf("Class 1") }
    var studentPresetSection by remember { mutableStateOf("A") }
    var studentPresetFee by remember { mutableStateOf(2000.0) }
    var bulkTarget by remember { mutableStateOf<Triple<String, String, Pair<Double, Int>>?>(null) }
    var paymentDialogStudentId by remember { mutableStateOf<Long?>(null) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var feeDialogStudentId by remember { mutableStateOf<Long?>(null) }
    var feeDialogClass by remember { mutableStateOf<String?>(null) }
    var showAddFeeDialog by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var studentPendingDelete by remember { mutableStateOf<StudentEntity?>(null) }
    var editingFee by remember { mutableStateOf<FeeRecordEntity?>(null) }
    var pendingExportClass by remember { mutableStateOf("All") }
    var pendingXlsxIsTemplate by remember { mutableStateOf(false) }
    var forceUpdateBypassedOnce by remember { mutableStateOf(false) }
    var pendingGoogleAction by remember { mutableStateOf("CONNECT") } // "CONNECT", "PUSH", "PULL"

    val snackbarHostState = remember { SnackbarHostState() }

    val handleGoogleTokenResult: (String) -> Unit = { token ->
        when (pendingGoogleAction) {
            "PUSH" -> viewModel.pushToMyGoogleSheet(token)
            "PULL" -> viewModel.pullFromMyGoogleSheet(token)
            else -> viewModel.handleGoogleAccessToken(token)
        }
    }

    val inAppGoogleConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        when (val outcome = GoogleAuthHelper.parseConsentResult(context, result.data)) {
            is GoogleAuthOutcome.Authorized -> handleGoogleTokenResult(outcome.accessToken)
            is GoogleAuthOutcome.Failed -> viewModel.showToast(outcome.message, isError = true)
            is GoogleAuthOutcome.NeedsConsent -> viewModel.showToast("Google permission was cancelled", isError = true)
        }
    }

    val triggerGoogleAction: (String) -> Unit = { action ->
        pendingGoogleAction = action
        val live = GoogleTokenHolder.getToken()
        if ((action == "PUSH" || action == "PULL") && !live.isNullOrBlank()) {
            handleGoogleTokenResult(live)
        } else {
            val activity = context as? Activity
            if (activity == null) {
                viewModel.showToast("Cannot start Google authorization from this screen", isError = true)
            } else {
                scope.launch {
                    when (val outcome = GoogleAuthHelper.authorize(activity)) {
                        is GoogleAuthOutcome.Authorized -> handleGoogleTokenResult(outcome.accessToken)
                        is GoogleAuthOutcome.NeedsConsent -> {
                            inAppGoogleConsentLauncher.launch(
                                IntentSenderRequest.Builder(outcome.intentSender).build()
                            )
                        }
                        is GoogleAuthOutcome.Failed -> viewModel.showToast(outcome.message, isError = true)
                    }
                }
            }
        }
    }

    val openPrivateSheetInBrowser: (String) -> Unit = { url ->
        val trimmed = url.trim()
        val parsed = try { Uri.parse(trimmed) } catch (_: Exception) { null }
        val host = parsed?.host?.lowercase().orEmpty()
        val isTrusted = parsed?.scheme.equals("https", ignoreCase = true) &&
            (host == "docs.google.com" || host == "drive.google.com")
        if (isTrusted && parsed != null) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, parsed))
            } catch (_: Exception) {
                viewModel.showToast("No browser or Google Sheets app available to open this link", isError = true)
            }
        } else {
            viewModel.showToast("Invalid Google Sheet link", isError = true)
        }
    }

    LaunchedEffect(uiState.message) {
        val msg = uiState.message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    // Reset bypass when a new update arrives
    LaunchedEffect(uiState.latestUpdate?.id, uiState.latestUpdate?.forceUpdate) {
        forceUpdateBypassedOnce = false
    }

    // SAF CSV Export (zero broad storage permissions)
    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val content = viewModel.exportCsvContent(pendingExportClass)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                }
                viewModel.showToast("Exported CSV for ${if (pendingExportClass == "All") "all students" else pendingExportClass}")
            } catch (e: Exception) {
                viewModel.showToast("Export failed: ${e.message}", isError = true)
            }
        }
    }

    // SAF Real MS Excel (.xlsx) Export & Template Download
    val exportXlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val bytes = viewModel.exportXlsxBytes(pendingExportClass, isTemplate = pendingXlsxIsTemplate)
                context.contentResolver.openOutputStream(uri)?.use { out -> out.write(bytes) }
                val label = if (pendingXlsxIsTemplate) "Excel template (.xlsx)" else "Excel ledger (.xlsx)"
                viewModel.showToast("Saved $label")
            } catch (e: Exception) {
                viewModel.showToast("Excel export failed: ${e.message}", isError = true)
            }
        }
    }

    // SAF Excel (.xlsx) or CSV Import → Smart Column Mapper
    val importSpreadsheetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            var fileName = "Spreadsheet"
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0 && cursor.moveToFirst()) {
                        fileName = cursor.getString(nameIdx) ?: "Spreadsheet"
                    }
                }
            } catch (_: Exception) { /* fallback name */ }
            scope.launch {
                XlsxHelper.readRawSheetFromUri(context, uri, fileName)
                    .onSuccess { raw -> viewModel.presentRawSheet(raw) }
                    .onFailure { viewModel.showToast("Could not read file: ${it.message}", isError = true) }
            }
        }
    }

    val triggerExportCsv: (String) -> Unit = { cls ->
        pendingExportClass = cls
        val safeCls = cls.lowercase().replace(" ", "_")
        exportCsvLauncher.launch("feeledger_${safeCls}_${uiState.settings.selectedMonth}.csv")
    }

    val triggerExportXlsx: (String, Boolean) -> Unit = { cls, isTemplate ->
        pendingExportClass = cls
        pendingXlsxIsTemplate = isTemplate
        val safeName = if (isTemplate) "feeledger_template.xlsx"
        else "feeledger_${cls.lowercase().replace(" ", "_")}_${uiState.settings.selectedMonth}.xlsx"
        exportXlsxLauncher.launch(safeName)
    }

    val triggerImportSpreadsheet: () -> Unit = {
        importSpreadsheetLauncher.launch(
            arrayOf(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "text/csv",
                "text/comma-separated-values",
                "text/plain",
                "*/*"
            )
        )
    }

    // Handle Android back button for sub-screens / non-home tabs
    BackHandler(enabled = drilldown !is DashboardDrilldown.None || selectedTab != AppTab.DASHBOARD) {
        viewModel.navigateBack()
    }

    // Clean initial loading state before deciding between AuthScreen and signed-in dashboard
    if (uiState.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    // Show Institution Auth Screen (Sign Up / Sign In / Forgot Password) when signed out
    if (!uiState.isSignedIn) {
        AuthScreen(
            authError = authError,
            authSuccess = authSuccess,
            recoveryInstitution = recoveryInstitution,
            autoSyncOnLogin = uiState.settings.autoSyncOnLogin,
            onToggleAutoSync = { viewModel.setAutoSyncOnLogin(it) },
            onSignIn = { code, user, pw -> viewModel.signIn(code, user, pw) },
            onSignUp = { name, code, email, mobile, adminId, pw, q, a, seed, logoPath ->
                viewModel.signUpInstitution(name, code, email, mobile, adminId, pw, q, a, seed, logoPath)
            },
            onLookupRecovery = { viewModel.lookupRecoveryInstitution(it) },
            onResetPassword = { ans, newPw -> viewModel.submitForgotPasswordReset(ans, newPw) },
            onClearRecovery = { viewModel.clearRecoveryInstitution() },
            onClearMessages = { viewModel.clearAuthMessages() },
            onEnterDemo = { viewModel.enterDemoWorkspace() },
            isGoogleBusy = isGoogleAuthBusy,
            onGoogleAuthorized = { token -> viewModel.handleGoogleAccessToken(token) },
            onGoogleError = { msg -> viewModel.showToast(msg, isError = true) }
        )
        return
    }

    val overdueCount = uiState.stats.criticalOverdueList.size
    val totalPendingDueCount = uiState.stats.allPendingDueList.size
    val reminderBadgeCount = if (com.example.data.FeeReminderWindow.evaluate(
            uiState.settings.reminderStartDay,
            uiState.settings.reminderEndDay
        ).isActive
    ) totalPendingDueCount else overdueCount

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val isMediumOrWide = maxWidth >= 600.dp
        val isSidebarWide = maxWidth >= 880.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = if (uiState.isErrorMessage) palette.critical.accent else MaterialTheme.colorScheme.primary,
                        contentColor = androidx.compose.ui.graphics.Color.White
                    )
                }
            },
            bottomBar = {
                if (!isMediumOrWide) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            val tabAccent = when (tab) {
                                AppTab.DASHBOARD -> palette.expected.accent
                                AppTab.CLASSES -> palette.violet
                                AppTab.LEDGER -> palette.teal
                                AppTab.OVERDUE -> palette.critical.accent
                                AppTab.ADMIN -> palette.delayed.accent
                            }
                            val icon = when (tab) {
                                AppTab.DASHBOARD -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
                                AppTab.CLASSES -> if (selected) Icons.Rounded.Class else Icons.Outlined.Class
                                AppTab.LEDGER -> if (selected) Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong
                                AppTab.OVERDUE -> if (selected) Icons.Rounded.Warning else Icons.Outlined.WarningAmber
                                AppTab.ADMIN -> if (selected) Icons.Rounded.AdminPanelSettings else Icons.Outlined.AdminPanelSettings
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                    selectedIconColor = tabAccent,
                                    selectedTextColor = tabAccent,
                                    indicatorColor = tabAccent.copy(alpha = 0.14f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                icon = {
                                    if (tab == AppTab.OVERDUE && reminderBadgeCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = palette.critical.accent) {
                                                    Text("$reminderBadgeCount")
                                                }
                                            }
                                        ) {
                                            Icon(icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (selectedTab == AppTab.DASHBOARD && drilldown is DashboardDrilldown.None) {
                    if (isMediumOrWide) {
                        ExtendedFloatingActionButton(
                            onClick = {
                                paymentDialogStudentId = null
                                showPaymentDialog = true
                            },
                            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            text = { Text("Record Payment") },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_record_payment")
                        )
                    } else {
                        FloatingActionButton(
                            onClick = {
                                paymentDialogStudentId = null
                                showPaymentDialog = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_record_payment")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_record_payment))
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
                // Adaptive Sidebar (PC) / NavigationRail (Tablet)
                if (isSidebarWide) {
                    PersistentSidebar(
                        schoolName = uiState.settings.schoolName,
                        logoPath = uiState.settings.activeLogoPath,
                        selectedTab = selectedTab,
                        overdueCount = reminderBadgeCount,
                        onSelectTab = { viewModel.selectTab(it) },
                        onOpenSettings = { showSettingsDialog = true }
                    )
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                } else if (isMediumOrWide) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = androidx.compose.ui.graphics.Color.White,
                                border = BorderStroke(1.5.dp, palette.gold),
                                modifier = Modifier
                                    .padding(vertical = 12.dp)
                                    .size(44.dp)
                            ) {
                                InstitutionLogoImage(
                                    logoPath = uiState.settings.activeLogoPath,
                                    contentDescription = stringResource(R.string.cd_school_crest),
                                    modifier = Modifier.fillMaxSize().padding(2.dp)
                                )
                            }
                        }
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            val icon = when (tab) {
                                AppTab.DASHBOARD -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
                                AppTab.CLASSES -> if (selected) Icons.Rounded.Class else Icons.Outlined.Class
                                AppTab.LEDGER -> if (selected) Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong
                                AppTab.OVERDUE -> if (selected) Icons.Rounded.Warning else Icons.Outlined.WarningAmber
                                AppTab.ADMIN -> if (selected) Icons.Rounded.AdminPanelSettings else Icons.Outlined.AdminPanelSettings
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    if (tab == AppTab.OVERDUE && reminderBadgeCount > 0) {
                                        BadgedBox(badge = { Badge(containerColor = palette.critical.accent) { Text("$reminderBadgeCount") } }) {
                                            Icon(icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                // Main Content Pane
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Top App Bar — Rich Royal Indigo-Sapphire Gradient
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    colors = listOf(palette.heroStart, palette.heroMid, palette.heroEnd)
                                )
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isMediumOrWide) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = androidx.compose.ui.graphics.Color.White,
                                    border = BorderStroke(1.5.dp, palette.gold),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    InstitutionLogoImage(
                                        logoPath = uiState.settings.activeLogoPath,
                                        contentDescription = stringResource(R.string.cd_school_crest),
                                        modifier = Modifier.fillMaxSize().padding(2.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "FeeLedger",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = androidx.compose.ui.graphics.Color.White
                                    )
                                    if (uiState.settings.activeUserRole.isNotBlank()) {
                                        Surface(
                                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.22f),
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = uiState.settings.activeUserRole,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = androidx.compose.ui.graphics.Color(0xFFFDE68A),
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = uiState.settings.schoolName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.82f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = {
                                    when {
                                        uiState.settings.activeGoogleSpreadsheetId.isNotBlank() -> triggerGoogleAction("PUSH")
                                        uiState.settings.gasWebAppUrl.isNotBlank() -> viewModel.pullFromGas()
                                        else -> showDataHubDialog = true
                                    }
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f))
                                    .testTag("topbar_sync_btn")
                            ) {
                                if (uiState.isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = androidx.compose.ui.graphics.Color.White
                                    )
                                } else {
                                    val cloudReady = uiState.settings.activeGoogleSpreadsheetId.isNotBlank() ||
                                        uiState.settings.gasWebAppUrl.isNotBlank()
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = stringResource(R.string.cd_sync_data),
                                        tint = if (cloudReady) androidx.compose.ui.graphics.Color(0xFF6EE7B7)
                                        else androidx.compose.ui.graphics.Color.White
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                onClick = { showSettingsDialog = true },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f))
                                    .testTag("topbar_settings_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = stringResource(R.string.cd_open_settings),
                                    tint = androidx.compose.ui.graphics.Color.White
                                )
                            }
                        }
                    }

                    // Google Play Automatic Update Ready Banner
                    if (isPlayUpdateDownloaded) {
                        Surface(
                            color = palette.received.accent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "App update downloaded and ready to install.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = androidx.compose.ui.graphics.Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                androidx.compose.material3.TextButton(
                                    onClick = onRestartForPlayUpdate,
                                    modifier = Modifier.testTag("play_update_restart_btn")
                                ) {
                                    Text(
                                        text = "Restart",
                                        color = androidx.compose.ui.graphics.Color(0xFFFDE68A),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Admin Update Banner (non-blocking)
                    AdminUpdateBanner(
                        update = uiState.latestUpdate,
                        onDismiss = { viewModel.dismissUpdateBanner(it) }
                    )

                    // Loading state or active tab content
                    if (uiState.isLoading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        when (selectedTab) {
                            AppTab.DASHBOARD -> DashboardScreen(
                                stats = uiState.stats,
                                schoolName = uiState.settings.schoolName,
                                countryCode = uiState.settings.defaultCountryCode,
                                drilldown = drilldown,
                                isWideScreen = isMediumOrWide,
                                onSelectMonth = { viewModel.selectMonth(it) },
                                onOpenDrilldown = { viewModel.openDrilldown(it) },
                                onNavigateBack = { viewModel.navigateBack() },
                                onOpenOverdueTab = { viewModel.selectTab(AppTab.OVERDUE) },
                                onRecordPaymentClick = { stId ->
                                    paymentDialogStudentId = stId
                                    showPaymentDialog = true
                                },
                                onAddFeeClick = { stId, cls ->
                                    feeDialogStudentId = stId
                                    feeDialogClass = cls
                                    showAddFeeDialog = true
                                },
                                onDeletePayment = { viewModel.deletePayment(it) },
                                onToastMessage = { viewModel.showToast(it) },
                                onOpenDataHub = { showDataHubDialog = true },
                                onOpenClassesTab = { viewModel.selectTab(AppTab.CLASSES) },
                                reminderStartDay = uiState.settings.reminderStartDay,
                                reminderEndDay = uiState.settings.reminderEndDay,
                                searchQuery = dashboardSearch,
                                onSearchChange = { viewModel.updateDashboardSearch(it) },
                                onEditStudent = { editingStudent = it },
                                onDeleteStudent = { studentPendingDelete = it },
                                onEditFeeRecord = { editingFee = it },
                                onDeleteFeeRecord = { viewModel.deleteFeeRecord(it) }
                            )

                            AppTab.CLASSES -> ClassesScreen(
                                stats = uiState.stats,
                                classSections = uiState.classSections,
                                onAddClassSection = { cls, sec, fee, teacher ->
                                    viewModel.addClassSection(cls, sec, fee, teacher)
                                },
                                onUpdateClassSection = { entity, applyToExisting ->
                                    viewModel.updateClassSection(entity, applyToExisting)
                                },
                                onDeleteClassSection = { id, alsoDeleteStudents ->
                                    viewModel.deleteClassSection(id, alsoDeleteStudents)
                                },
                                onSeedPreset = { viewModel.seedClassPreset(it) },
                                onOpenDataHub = { showDataHubDialog = true },
                                onBulkAddStudents = { cls, sec, fee, nextRoll ->
                                    bulkTarget = Triple(cls, sec, fee to nextRoll)
                                },
                                onAddSingleStudent = { cls, sec, fee ->
                                    studentPresetClass = cls
                                    studentPresetSection = sec
                                    studentPresetFee = fee
                                    showAddStudentDialog = true
                                },
                                onAddFeeForClass = { cls ->
                                    feeDialogStudentId = null
                                    feeDialogClass = cls
                                    showAddFeeDialog = true
                                },
                                onOpenLedgerForClass = { cls ->
                                    viewModel.updateLedgerClassFilter(cls)
                                    viewModel.selectTab(AppTab.LEDGER)
                                },
                                onExportClass = { cls -> triggerExportXlsx(cls, false) }
                            )

                            AppTab.LEDGER -> LedgerScreen(
                                stats = uiState.stats,
                                schoolName = uiState.settings.schoolName,
                                countryCode = uiState.settings.defaultCountryCode,
                                searchQuery = ledgerSearch,
                                classFilter = ledgerClassFilter,
                                bucketFilter = ledgerBucketFilter,
                                isWideScreen = isSidebarWide,
                                onSearchChange = { viewModel.updateLedgerSearch(it) },
                                onClassFilterChange = { viewModel.updateLedgerClassFilter(it) },
                                onBucketFilterChange = { viewModel.updateLedgerBucketFilter(it) },
                                onStudentClick = { stId ->
                                    viewModel.selectTab(AppTab.DASHBOARD)
                                    viewModel.openDrilldown(DashboardDrilldown.StudentDetail(stId))
                                },
                                onRecordPayment = { stId ->
                                    paymentDialogStudentId = stId
                                    showPaymentDialog = true
                                },
                                onAddFee = { stId, cls ->
                                    feeDialogStudentId = stId
                                    feeDialogClass = cls
                                    showAddFeeDialog = true
                                },
                                onAddStudent = {
                                    studentPresetClass = if (ledgerClassFilter == "All") {
                                        uiState.classSections.firstOrNull()?.className ?: "Class 1"
                                    } else ledgerClassFilter
                                    studentPresetSection = "A"
                                    studentPresetFee = uiState.classSections
                                        .find { it.className == studentPresetClass }
                                        ?.defaultMonthlyFee ?: 2000.0
                                    showAddStudentDialog = true
                                },
                                onExportCsv = triggerExportCsv,
                                onImportCsv = triggerImportSpreadsheet,
                                onOpenDataHub = { showDataHubDialog = true },
                                onToastMessage = { viewModel.showToast(it) },
                                onEditStudent = { editingStudent = it },
                                onDeleteStudent = { studentPendingDelete = it }
                            )

                            AppTab.OVERDUE -> OverdueScreen(
                                stats = uiState.stats,
                                schoolName = uiState.settings.schoolName,
                                countryCode = uiState.settings.defaultCountryCode,
                                classFilter = overdueClassFilter,
                                showOnlyChecked = showOnlyCheckedOverdue,
                                isWideScreen = isSidebarWide,
                                onClassFilterChange = { viewModel.updateOverdueClassFilter(it) },
                                onShowOnlyCheckedChange = { viewModel.toggleShowOnlyCheckedOverdue(it) },
                                onToggleStudentSelected = { id, sel -> viewModel.toggleRedListSelection(id, sel) },
                                onSetBatchSelected = { ids, sel -> viewModel.setAllRedListSelection(ids, sel) },
                                onStartSendQueue = { viewModel.startSendQueue(it) },
                                onRecordPayment = { stId ->
                                    paymentDialogStudentId = stId
                                    showPaymentDialog = true
                                },
                                onToastMessage = { viewModel.showToast(it) },
                                preferredWhatsAppApp = uiState.settings.preferredWhatsAppApp,
                                schoolWhatsAppNumber = uiState.settings.schoolWhatsAppNumber,
                                reminderStartDay = uiState.settings.reminderStartDay,
                                reminderEndDay = uiState.settings.reminderEndDay,
                                onChangePreferredWhatsApp = { appKey ->
                                    viewModel.saveReminderPreferences(
                                        preferredWhatsAppApp = appKey,
                                        schoolWhatsAppNumber = uiState.settings.schoolWhatsAppNumber,
                                        startDay = uiState.settings.reminderStartDay,
                                        endDay = uiState.settings.reminderEndDay
                                    )
                                }
                            )

                            AppTab.ADMIN -> AdminScreen(
                                settings = uiState.settings,
                                staffAccounts = uiState.staffAccounts,
                                updateHistory = uiState.updateHistory,
                                onCreateStaff = { name, role, uid, pw -> viewModel.createStaffAccount(name, role, uid, pw) },
                                onToggleStaffActive = { id, active -> viewModel.toggleStaffActive(id, active) },
                                onResetStaffPassword = { id, pw -> viewModel.resetStaffPassword(id, pw) },
                                onDeleteStaff = { id -> viewModel.deleteStaffAccount(id) },
                                onPublishUpdate = { v, t, n, f, b -> viewModel.publishAdminUpdate(v, t, n, f, b) },
                                onClearActiveUpdate = { viewModel.clearActiveUpdate() },
                                onSignOut = {
                                    GoogleAuthHelper.clearCachedToken(context)
                                    viewModel.signOut()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Force Update Blocking Modal
    val activeUpdate = uiState.latestUpdate
    if (activeUpdate != null && activeUpdate.isActive && activeUpdate.forceUpdate && !forceUpdateBypassedOnce && selectedTab != AppTab.ADMIN) {
        ForceUpdateBlockingDialog(
            update = activeUpdate,
            onAcknowledgeForAdminTest = { forceUpdateBypassedOnce = true },
            onOpenAdminTab = {
                forceUpdateBypassedOnce = true
                viewModel.selectTab(AppTab.ADMIN)
            }
        )
    }

    // Modals & Helpers
    if (showPaymentDialog) {
        RecordPaymentDialog(
            students = uiState.stats.allSummaries,
            preselectedStudentId = paymentDialogStudentId,
            defaultMonth = uiState.settings.selectedMonth,
            onDismiss = { showPaymentDialog = false },
            onConfirm = { stId, mk, amt, mode, rcp, note ->
                viewModel.recordPayment(stId, mk, amt, mode, rcp, note)
            }
        )
    }

    if (showAddFeeDialog) {
        AddFeeOrFineDialog(
            students = uiState.stats.allSummaries,
            classes = uiState.stats.classes,
            preselectedStudentId = feeDialogStudentId,
            preselectedClass = feeDialogClass,
            defaultMonth = uiState.settings.selectedMonth,
            onDismiss = { showAddFeeDialog = false },
            onConfirm = { ids, mk, title, amt, cat, due ->
                viewModel.addFeeOrFine(ids, mk, title, amt, cat, due)
            }
        )
    }

    if (showAddStudentDialog) {
        AddStudentDialog(
            preselectedClass = studentPresetClass,
            preselectedSection = studentPresetSection,
            preselectedFee = studentPresetFee,
            onDismiss = { showAddStudentDialog = false },
            onConfirm = { name, parent, mobile, cls, sec, roll, admNo, payerType, fee ->
                viewModel.addStudent(name, parent, mobile, cls, sec, roll, payerType, fee, admissionNumber = admNo)
            }
        )
    }

    editingStudent?.let { st ->
        EditStudentDialog(
            student = st,
            onDismiss = { editingStudent = null },
            onSave = { name, parent, mobile, cls, sec, roll, admNo, payerType, fee ->
                viewModel.updateStudent(st, name, parent, mobile, cls, sec, roll, admNo, payerType, fee)
            },
            onDelete = {
                viewModel.deleteStudent(st)
                if ((drilldown as? DashboardDrilldown.StudentDetail)?.studentId == st.id) {
                    viewModel.navigateBack()
                }
            }
        )
    }

    studentPendingDelete?.let { st ->
        AlertDialog(
            onDismissRequest = { studentPendingDelete = null },
            title = { Text("Remove ${st.name}?", fontWeight = FontWeight.Bold) },
            text = { Text("This permanently deletes ${st.name} along with all fee charges and payment receipts.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteStudent(st)
                        if ((drilldown as? DashboardDrilldown.StudentDetail)?.studentId == st.id) {
                            viewModel.navigateBack()
                        }
                        studentPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.critical.accent),
                    modifier = Modifier.testTag("confirm_delete_student_btn")
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { studentPendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    editingFee?.let { fee ->
        EditFeeRecordDialog(
            fee = fee,
            onDismiss = { editingFee = null },
            onSave = { title, amt, cat, due ->
                viewModel.updateFeeRecord(fee, title, amt, cat, due)
            },
            onDelete = { viewModel.deleteFeeRecord(fee.id) }
        )
    }

    bulkTarget?.let { (cls, sec, feeRoll) ->
        BulkAddStudentsDialog(
            className = cls,
            section = sec,
            defaultMonthlyFee = feeRoll.first,
            startingRollNumber = feeRoll.second,
            onDismiss = { bulkTarget = null },
            onSaveAll = { rows -> viewModel.bulkAddStudents(cls, sec, feeRoll.first, rows) }
        )
    }

    if (showDataHubDialog) {
        DataHubDialog(
            settings = uiState.settings,
            isSyncing = uiState.isSyncing,
            isFetchingSheet = isFetchingSheet,
            onDismiss = { showDataHubDialog = false },
            onPickExcelOrCsv = triggerImportSpreadsheet,
            onDownloadXlsxTemplate = { triggerExportXlsx("All", true) },
            onExportXlsx = { triggerExportXlsx("All", false) },
            onFetchGoogleSheet = { url ->
                viewModel.fetchGoogleSheet(url)
                showDataHubDialog = false
            },
            onPullGas = { viewModel.pullFromGas() },
            onPushGas = { viewModel.pushToGas() },
            onToggleAutoSyncOnLogin = { viewModel.setAutoSyncOnLogin(it) },
            onOpenSettings = { showSettingsDialog = true },
            hasLiveGoogleToken = GoogleTokenHolder.hasToken(),
            onConnectGoogleSheet = { triggerGoogleAction("CONNECT") },
            onPushPrivateSheet = { triggerGoogleAction("PUSH") },
            onPullPrivateSheet = { triggerGoogleAction("PULL") },
            onOpenPrivateSheet = openPrivateSheetInBrowser
        )
    }

    pendingRawSheet?.let { raw ->
        ColumnMappingDialog(
            rawSheet = raw,
            availableClasses = (uiState.classSections.map { it.className } + uiState.stats.classes).distinct(),
            onDismiss = { viewModel.dismissRawSheet() },
            onConfirmImport = { mapping, defClass, defSec, defFee ->
                viewModel.confirmMappedImport(raw, mapping, defClass, defSec, defFee)
            }
        )
    }

    if (sendQueue.isActive) {
        WhatsAppSendQueueDialog(
            queueState = sendQueue,
            allSummaries = uiState.stats.allSummaries,
            schoolName = uiState.settings.schoolName,
            countryCode = uiState.settings.defaultCountryCode,
            selectedMonth = uiState.settings.selectedMonth,
            onOpenAndAdvance = { viewModel.markQueueItemSentAndAdvance() },
            onSkip = { viewModel.skipQueueItemAndAdvance() },
            onClose = { viewModel.closeSendQueue() },
            onToastMessage = { viewModel.showToast(it) },
            preferredWhatsAppApp = uiState.settings.preferredWhatsAppApp,
            schoolWhatsAppNumber = uiState.settings.schoolWhatsAppNumber,
            reminderStartDay = uiState.settings.reminderStartDay,
            reminderEndDay = uiState.settings.reminderEndDay
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(
            settings = uiState.settings,
            isSyncing = uiState.isSyncing,
            onDismiss = { showSettingsDialog = false },
            onSaveSettings = { school, code, url -> viewModel.saveSettings(school, code, url) },
            onPullGas = { school, code, url -> viewModel.pullFromGas(school, code, url) },
            onPushGas = { school, code, url -> viewModel.pushToGas(school, code, url) },
            onImportCsv = {
                showSettingsDialog = false
                showDataHubDialog = true
            },
            onExportCsv = { triggerExportXlsx("All", false) },
            onLoadSampleData = { viewModel.loadSampleDataReset() },
            onClearAllData = { viewModel.clearAllData() },
            onUpdateLogo = { viewModel.updateInstitutionLogo(it) },
            onSignOut = {
                showSettingsDialog = false
                GoogleAuthHelper.clearCachedToken(context)
                viewModel.signOut()
            },
            onSaveReminderPreferences = { prefApp, waNum, startDay, endDay ->
                viewModel.saveReminderPreferences(prefApp, waNum, startDay, endDay)
            }
        )
    }
}

@Composable
private fun PersistentSidebar(
    schoolName: String,
    logoPath: String,
    selectedTab: AppTab,
    overdueCount: Int,
    onSelectTab: (AppTab) -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalLedgerPalette.current
    Column(
        modifier = Modifier
            .width(244.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        colors = listOf(palette.heroStart, palette.heroEnd)
                    )
                )
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = androidx.compose.ui.graphics.Color.White,
                    border = BorderStroke(1.5.dp, palette.gold),
                    modifier = Modifier.size(44.dp)
                ) {
                    InstitutionLogoImage(
                        logoPath = logoPath,
                        contentDescription = stringResource(R.string.cd_school_crest),
                        modifier = Modifier.fillMaxSize().padding(2.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        "FeeLedger",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = androidx.compose.ui.graphics.Color.White
                    )
                    Text(
                        schoolName,
                        style = MaterialTheme.typography.labelSmall,
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        AppTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            val tabAccent = when (tab) {
                AppTab.DASHBOARD -> palette.expected.accent
                AppTab.CLASSES -> palette.violet
                AppTab.LEDGER -> palette.teal
                AppTab.OVERDUE -> palette.critical.accent
                AppTab.ADMIN -> palette.delayed.accent
            }
            val icon = when (tab) {
                AppTab.DASHBOARD -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
                AppTab.CLASSES -> if (selected) Icons.Rounded.Class else Icons.Outlined.Class
                AppTab.LEDGER -> if (selected) Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong
                AppTab.OVERDUE -> if (selected) Icons.Rounded.Warning else Icons.Outlined.WarningAmber
                AppTab.ADMIN -> if (selected) Icons.Rounded.AdminPanelSettings else Icons.Outlined.AdminPanelSettings
            }
            Surface(
                onClick = { onSelectTab(tab) },
                color = if (selected) tabAccent.copy(alpha = 0.13f) else androidx.compose.ui.graphics.Color.Transparent,
                border = if (selected) BorderStroke(1.dp, tabAccent.copy(alpha = 0.35f)) else null,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sidebar_${tab.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = if (selected) tabAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) tabAccent else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (tab == AppTab.OVERDUE && overdueCount > 0) {
                        Surface(
                            color = palette.critical.accent,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "$overdueCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))
        Surface(
            onClick = onOpenSettings,
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(10.dp))
                Text("Settings & Sync", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
