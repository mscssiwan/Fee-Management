package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.AddFeeOrFineDialog
import com.example.ui.components.AddStudentDialog
import com.example.ui.components.AdminUpdateBanner
import com.example.ui.components.CsvImportPreviewDialog
import com.example.ui.components.ForceUpdateBlockingDialog
import com.example.ui.components.RecordPaymentDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.components.WhatsAppSendQueueDialog
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.OverdueScreen
import com.example.ui.theme.LocalLedgerPalette

@Composable
fun FeeLedgerApp(viewModel: FeeLedgerViewModel) {
    val context = LocalContext.current
    val palette = LocalLedgerPalette.current

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val drilldown by viewModel.drilldown.collectAsStateWithLifecycle()
    val ledgerSearch by viewModel.ledgerSearch.collectAsStateWithLifecycle()
    val ledgerClassFilter by viewModel.ledgerClassFilter.collectAsStateWithLifecycle()
    val ledgerBucketFilter by viewModel.ledgerBucketFilter.collectAsStateWithLifecycle()
    val showOnlyCheckedOverdue by viewModel.showOnlyCheckedOverdue.collectAsStateWithLifecycle()
    val overdueClassFilter by viewModel.overdueClassFilter.collectAsStateWithLifecycle()
    val sendQueue by viewModel.sendQueue.collectAsStateWithLifecycle()
    val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()
    val pendingCsvPreview by viewModel.pendingCsvPreview.collectAsStateWithLifecycle()

    // Dialog states
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showAddStudentDialog by remember { mutableStateOf(false) }
    var paymentDialogStudentId by remember { mutableStateOf<Long?>(null) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var feeDialogStudentId by remember { mutableStateOf<Long?>(null) }
    var feeDialogClass by remember { mutableStateOf<String?>(null) }
    var showAddFeeDialog by remember { mutableStateOf(false) }
    var pendingExportClass by remember { mutableStateOf("All") }
    var forceUpdateBypassedOnce by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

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

    // SAF CSV Import (zero broad storage permissions)
    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                viewModel.prepareCsvImport(raw)
            } catch (e: Exception) {
                viewModel.showToast("Could not read CSV: ${e.message}", isError = true)
            }
        }
    }

    val triggerExportCsv: (String) -> Unit = { cls ->
        pendingExportClass = cls
        val safeCls = cls.lowercase().replace(" ", "_")
        exportCsvLauncher.launch("feeledger_${safeCls}_${uiState.settings.selectedMonth}.csv")
    }

    val triggerImportCsv: () -> Unit = {
        importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
    }

    // Handle Android back button for sub-screens / non-home tabs
    BackHandler(enabled = drilldown !is DashboardDrilldown.None || selectedTab != AppTab.DASHBOARD) {
        viewModel.navigateBack()
    }

    val overdueCount = uiState.stats.criticalOverdueList.size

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
                                AppTab.LEDGER -> palette.teal
                                AppTab.OVERDUE -> palette.critical.accent
                                AppTab.ADMIN -> palette.violet
                            }
                            val icon = when (tab) {
                                AppTab.DASHBOARD -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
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
                                    if (tab == AppTab.OVERDUE && overdueCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = palette.critical.accent) {
                                                    Text("$overdueCount")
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
                        selectedTab = selectedTab,
                        overdueCount = overdueCount,
                        onSelectTab = { viewModel.selectTab(it) },
                        onOpenSettings = { showSettingsDialog = true }
                    )
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                } else if (isMediumOrWide) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            Image(
                                painter = painterResource(R.drawable.img_school_crest),
                                contentDescription = stringResource(R.string.cd_school_crest),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .padding(vertical = 12.dp)
                                    .size(40.dp)
                                    .clip(CircleShape)
                            )
                        }
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            val icon = when (tab) {
                                AppTab.DASHBOARD -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
                                AppTab.LEDGER -> if (selected) Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong
                                AppTab.OVERDUE -> if (selected) Icons.Rounded.Warning else Icons.Outlined.WarningAmber
                                AppTab.ADMIN -> if (selected) Icons.Rounded.AdminPanelSettings else Icons.Outlined.AdminPanelSettings
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    if (tab == AppTab.OVERDUE && overdueCount > 0) {
                                        BadgedBox(badge = { Badge(containerColor = palette.critical.accent) { Text("$overdueCount") } }) {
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
                                    shape = CircleShape,
                                    color = androidx.compose.ui.graphics.Color.White,
                                    border = BorderStroke(2.dp, palette.gold),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.img_school_crest),
                                        contentDescription = stringResource(R.string.cd_school_crest),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "FeeLedger",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = androidx.compose.ui.graphics.Color.White
                                )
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
                                    if (uiState.settings.gasWebAppUrl.isNotBlank()) {
                                        viewModel.pullFromGas()
                                    } else {
                                        showSettingsDialog = true
                                        viewModel.showToast("Connect a Google Apps Script URL to sync online")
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
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = stringResource(R.string.cd_sync_data),
                                        tint = if (uiState.settings.gasWebAppUrl.isNotBlank()) androidx.compose.ui.graphics.Color(0xFF6EE7B7)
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

                    // Admin Update Banner (non-blocking)
                    AdminUpdateBanner(
                        update = uiState.latestUpdate,
                        onDismiss = { viewModel.dismissUpdateBanner(it) },
                        onViewDetails = { viewModel.selectTab(AppTab.ADMIN) }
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
                                onToastMessage = { viewModel.showToast(it) }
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
                                onAddStudent = { showAddStudentDialog = true },
                                onExportCsv = triggerExportCsv,
                                onImportCsv = triggerImportCsv,
                                onToastMessage = { viewModel.showToast(it) }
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
                                onToastMessage = { viewModel.showToast(it) }
                            )

                            AppTab.ADMIN -> AdminScreen(
                                settings = uiState.settings,
                                isUnlocked = isAdminUnlocked,
                                updateHistory = uiState.updateHistory,
                                onSetupPin = { viewModel.setupAdminPin(it) },
                                onUnlock = { viewModel.unlockAdmin(it) },
                                onLock = { viewModel.lockAdmin() },
                                onPublishUpdate = { v, t, n, f, b -> viewModel.publishAdminUpdate(v, t, n, f, b) },
                                onClearActiveUpdate = { viewModel.clearActiveUpdate() }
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
            onDismiss = { showAddStudentDialog = false },
            onConfirm = { name, parent, mobile, cls, sec, roll, payerType, fee ->
                viewModel.addStudent(name, parent, mobile, cls, sec, roll, payerType, fee)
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
            onToastMessage = { viewModel.showToast(it) }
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
            onImportCsv = triggerImportCsv,
            onExportCsv = { triggerExportCsv("All") },
            onLoadSampleData = { viewModel.loadSampleDataReset() }
        )
    }

    pendingCsvPreview?.let { preview ->
        CsvImportPreviewDialog(
            preview = preview,
            onDismiss = { viewModel.dismissCsvPreview() },
            onConfirm = { viewModel.confirmCsvImport() }
        )
    }
}

@Composable
private fun PersistentSidebar(
    schoolName: String,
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
                    shape = CircleShape,
                    color = androidx.compose.ui.graphics.Color.White,
                    border = BorderStroke(2.dp, palette.gold),
                    modifier = Modifier.size(40.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_school_crest),
                        contentDescription = stringResource(R.string.cd_school_crest),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.padding(2.dp).clip(CircleShape)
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
                AppTab.LEDGER -> palette.teal
                AppTab.OVERDUE -> palette.critical.accent
                AppTab.ADMIN -> palette.violet
            }
            val icon = when (tab) {
                AppTab.DASHBOARD -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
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
