package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AdminUpdateEntity
import com.example.data.AppSettingsEntity
import com.example.data.BucketCategory
import com.example.data.ClassSectionEntity
import com.example.data.ColumnMapping
import com.example.data.CsvHelper
import com.example.data.FeeLedgerRepository
import com.example.data.FeeRecordEntity
import com.example.data.GoogleSheetUrlHelper
import com.example.data.GoogleTokenHolder
import com.example.data.InstitutionEntity
import com.example.data.LedgerCalculator
import com.example.data.MonthlyDashboardStats
import com.example.data.RawSheetData
import com.example.data.StaffAccountEntity
import com.example.data.StudentEntity
import com.example.data.StudentLedgerSummary
import com.example.data.XlsxHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    DASHBOARD("Dashboard"),
    CLASSES("Classes"),
    LEDGER("Ledger"),
    OVERDUE("Reminders"),
    ADMIN("Admin")
}

sealed class DashboardDrilldown {
    data object None : DashboardDrilldown()
    data object ClassBreakdownView : DashboardDrilldown()
    data class ClassStudents(val className: String) : DashboardDrilldown()
    data object PaidReceipts : DashboardDrilldown()
    data object DelayedRegular : DashboardDrilldown()
    data class StudentDetail(val studentId: Long) : DashboardDrilldown()
}

data class SendQueueState(
    val isActive: Boolean = false,
    val queueStudentIds: List<Long> = emptyList(),
    val currentIndex: Int = 0,
    val sentIds: Set<Long> = emptySet(),
    val skippedIds: Set<Long> = emptySet()
)

data class FeeLedgerUiState(
    val isLoading: Boolean = true,
    val settings: AppSettingsEntity = AppSettingsEntity(),
    val stats: MonthlyDashboardStats = LedgerCalculator.compute("2026-12", emptyList(), emptyList(), emptyList()),
    val classSections: List<ClassSectionEntity> = emptyList(),
    val staffAccounts: List<StaffAccountEntity> = emptyList(),
    val institutions: List<InstitutionEntity> = emptyList(),
    val latestUpdate: AdminUpdateEntity? = null,
    val updateHistory: List<AdminUpdateEntity> = emptyList(),
    val isSyncing: Boolean = false,
    val message: String? = null,
    val isErrorMessage: Boolean = false
) {
    val isSignedIn: Boolean get() = settings.activeInstitutionId > 0L
    val isAdmin: Boolean get() = settings.activeUserRole == AppSettingsEntity.ROLE_ADMIN
    val isPrincipal: Boolean get() = settings.activeUserRole == AppSettingsEntity.ROLE_PRINCIPAL
    val isCashier: Boolean get() = settings.activeUserRole == AppSettingsEntity.ROLE_CASHIER
}

class FeeLedgerViewModel(
    private val repository: FeeLedgerRepository
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(AppTab.DASHBOARD)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _drilldown = MutableStateFlow<DashboardDrilldown>(DashboardDrilldown.None)
    val drilldown: StateFlow<DashboardDrilldown> = _drilldown.asStateFlow()

    private val _dashboardSearch = MutableStateFlow("")
    val dashboardSearch: StateFlow<String> = _dashboardSearch.asStateFlow()

    private val _ledgerSearch = MutableStateFlow("")
    val ledgerSearch: StateFlow<String> = _ledgerSearch.asStateFlow()

    private val _ledgerClassFilter = MutableStateFlow("All")
    val ledgerClassFilter: StateFlow<String> = _ledgerClassFilter.asStateFlow()

    private val _ledgerBucketFilter = MutableStateFlow(BucketCategory.ALL)
    val ledgerBucketFilter: StateFlow<BucketCategory> = _ledgerBucketFilter.asStateFlow()

    private val _showOnlyCheckedOverdue = MutableStateFlow(false)
    val showOnlyCheckedOverdue: StateFlow<Boolean> = _showOnlyCheckedOverdue.asStateFlow()

    private val _overdueClassFilter = MutableStateFlow("All")
    val overdueClassFilter: StateFlow<String> = _overdueClassFilter.asStateFlow()

    private val _sendQueue = MutableStateFlow(SendQueueState())
    val sendQueue: StateFlow<SendQueueState> = _sendQueue.asStateFlow()

    private val _pendingRawSheet = MutableStateFlow<RawSheetData?>(null)
    val pendingRawSheet: StateFlow<RawSheetData?> = _pendingRawSheet.asStateFlow()

    private val _isFetchingSheet = MutableStateFlow(false)
    val isFetchingSheet: StateFlow<Boolean> = _isFetchingSheet.asStateFlow()

    private val _recoveryInstitution = MutableStateFlow<InstitutionEntity?>(null)
    val recoveryInstitution: StateFlow<InstitutionEntity?> = _recoveryInstitution.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _authSuccess = MutableStateFlow<String?>(null)
    val authSuccess: StateFlow<String?> = _authSuccess.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    private val _isGoogleAuthBusy = MutableStateFlow(false)
    val isGoogleAuthBusy: StateFlow<Boolean> = _isGoogleAuthBusy.asStateFlow()
    private val _isReady = MutableStateFlow(false)
    private val _snackbarMessage = MutableStateFlow<Pair<String, Boolean>?>(null)

    private val coreDataFlow = combine(
        repository.studentsFlow,
        repository.feeRecordsFlow,
        repository.paymentsFlow,
        repository.settingsFlow,
        repository.staffFlow
    ) { students, fees, payments, settings, staff ->
        CoreSnapshot(students, fees, payments, settings, staff)
    }

    private val metaDataFlow = combine(
        repository.latestAdminUpdateFlow,
        repository.allAdminUpdatesFlow,
        repository.allInstitutionsFlow,
        _isSyncing,
        _isReady
    ) { latest, history, institutions, syncing, ready ->
        MetaSnapshot(latest, history, institutions, syncing, ready)
    }

    val uiState: StateFlow<FeeLedgerUiState> = combine(
        coreDataFlow,
        metaDataFlow,
        repository.classSectionsFlow,
        _snackbarMessage
    ) { core, meta, classSections, msgPair ->
        val stats = LedgerCalculator.compute(core.settings.selectedMonth, core.students, core.fees, core.payments)
        FeeLedgerUiState(
            isLoading = !meta.ready,
            settings = core.settings,
            stats = stats,
            classSections = classSections,
            staffAccounts = core.staff,
            institutions = meta.institutions,
            latestUpdate = meta.latest,
            updateHistory = meta.history,
            isSyncing = meta.syncing,
            message = msgPair?.first,
            isErrorMessage = msgPair?.second ?: false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FeeLedgerUiState()
    )

    init {
        viewModelScope.launch {
            try {
                repository.ensureInitialized()
            } catch (_: Exception) {
                // Allow AuthScreen to render even if initial seeding fails
            } finally {
                _isReady.value = true
            }
        }
    }

    // --- Auth Actions ---

    fun clearAuthMessages() {
        _authError.value = null
        _authSuccess.value = null
    }

    fun signIn(institutionCode: String, userIdOrEmail: String, password: String) {
        clearAuthMessages()
        viewModelScope.launch {
            repository.signIn(institutionCode, userIdOrEmail, password)
                .onSuccess { msg ->
                    _selectedTab.value = AppTab.DASHBOARD
                    _drilldown.value = DashboardDrilldown.None
                    showToast(msg)
                    val s = uiState.value.settings
                    if (s.autoSyncOnLogin && s.gasWebAppUrl.isNotBlank() && s.activeGoogleSpreadsheetId.isBlank()) {
                        _isSyncing.value = true
                        repository.syncPullFromGas()
                            .onSuccess { syncMsg -> showToast("Auto-synced: $syncMsg") }
                            .onFailure { showToast("Signed in offline (cloud sync skipped)", isError = false) }
                        _isSyncing.value = false
                    }
                }
                .onFailure { _authError.value = it.message ?: "Sign in failed" }
        }
    }

    fun handleGoogleAccessToken(accessToken: String) {
        clearAuthMessages()
        _isGoogleAuthBusy.value = true
        viewModelScope.launch {
            repository.signInOrRegisterWithGoogle(accessToken)
                .onSuccess { msg ->
                    _selectedTab.value = AppTab.DASHBOARD
                    _drilldown.value = DashboardDrilldown.None
                    showToast(msg)
                }
                .onFailure { err ->
                    _authError.value = err.message ?: "Google Sheet setup failed. Please try again."
                }
            _isGoogleAuthBusy.value = false
        }
    }

    fun pushToMyGoogleSheet(freshToken: String? = null) {
        val token = freshToken ?: GoogleTokenHolder.getToken()
        if (token.isNullOrBlank()) {
            showToast("Session expired. Tap 'Reconnect Gmail' to upload to your Google Sheet.", isError = true)
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            repository.syncPushToGoogleSheet(token)
                .onSuccess { showToast(it) }
                .onFailure { showToast("Sheet upload failed: ${it.message}", isError = true) }
            _isSyncing.value = false
        }
    }

    fun pullFromMyGoogleSheet(freshToken: String? = null) {
        val token = freshToken ?: GoogleTokenHolder.getToken()
        if (token.isNullOrBlank()) {
            showToast("Session expired. Tap 'Reconnect Gmail' to sync from your Google Sheet.", isError = true)
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            repository.syncPullFromGoogleSheet(token)
                .onSuccess { showToast(it) }
                .onFailure { showToast("Sheet sync failed: ${it.message}", isError = true) }
            _isSyncing.value = false
        }
    }

    fun setAutoSyncOnLogin(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoSyncOnLogin(enabled)
        }
    }

    fun signUpInstitution(
        institutionName: String,
        institutionCode: String,
        email: String,
        mobile: String,
        adminUserId: String,
        password: String,
        recoveryQuestion: String,
        recoveryAnswer: String,
        seedSampleData: Boolean,
        logoPath: String = ""
    ) {
        clearAuthMessages()
        viewModelScope.launch {
            repository.registerInstitution(
                institutionName, institutionCode, email, mobile,
                adminUserId, password, recoveryQuestion, recoveryAnswer, seedSampleData, logoPath
            ).onSuccess { inst ->
                _selectedTab.value = AppTab.DASHBOARD
                _drilldown.value = DashboardDrilldown.None
                showToast("Welcome! ${inst.institutionName} registered (Code: ${inst.institutionCode})")
            }.onFailure {
                _authError.value = it.message ?: "Registration failed"
            }
        }
    }

    fun updateInstitutionLogo(logoPath: String) {
        viewModelScope.launch {
            repository.updateActiveInstitutionLogo(logoPath)
            showToast(if (logoPath.isBlank()) "School logo reset to default" else "School logo updated locally")
        }
    }

    fun enterDemoWorkspace() {
        clearAuthMessages()
        viewModelScope.launch {
            repository.enterDemoWorkspace()
            _selectedTab.value = AppTab.DASHBOARD
            _drilldown.value = DashboardDrilldown.None
            showToast("Clean school workspace ready. Create classes & add students.")
        }
    }

    fun signOut() {
        viewModelScope.launch {
            GoogleTokenHolder.clear()
            repository.signOut()
            _selectedTab.value = AppTab.DASHBOARD
            _drilldown.value = DashboardDrilldown.None
            clearAuthMessages()
            showToast("Signed out safely")
        }
    }

    fun lookupRecoveryInstitution(identifier: String) {
        clearAuthMessages()
        viewModelScope.launch {
            repository.findRecoveryInstitution(identifier)
                .onSuccess { _recoveryInstitution.value = it }
                .onFailure { _authError.value = it.message ?: "Institution not found" }
        }
    }

    fun clearRecoveryInstitution() {
        _recoveryInstitution.value = null
        clearAuthMessages()
    }

    fun submitForgotPasswordReset(recoveryAnswer: String, newPassword: String) {
        val inst = _recoveryInstitution.value ?: return
        clearAuthMessages()
        viewModelScope.launch {
            repository.resetAdminPasswordWithRecovery(inst.id, recoveryAnswer, newPassword)
                .onSuccess { msg ->
                    _recoveryInstitution.value = null
                    _authSuccess.value = msg
                }
                .onFailure { _authError.value = it.message ?: "Reset failed" }
        }
    }

    // --- Principal & Cashier Staff Account Control (Admin only) ---

    fun createStaffAccount(fullName: String, role: String, userId: String, password: String) {
        viewModelScope.launch {
            repository.createStaffAccount(fullName, role, userId, password)
                .onSuccess { stf -> showToast("Created ${stf.role} account '${stf.userId}' for ${stf.fullName}") }
                .onFailure { showToast(it.message ?: "Could not create account", isError = true) }
        }
    }

    fun toggleStaffActive(staffId: Long, isActive: Boolean) {
        viewModelScope.launch {
            repository.toggleStaffActive(staffId, isActive)
                .onSuccess { showToast(if (isActive) "Staff account enabled" else "Staff account disabled") }
                .onFailure { showToast(it.message ?: "Action denied", isError = true) }
        }
    }

    fun resetStaffPassword(staffId: Long, newPassword: String) {
        viewModelScope.launch {
            repository.resetStaffPassword(staffId, newPassword)
                .onSuccess { showToast("Staff password updated securely") }
                .onFailure { showToast(it.message ?: "Could not update password", isError = true) }
        }
    }

    fun deleteStaffAccount(staffId: Long) {
        viewModelScope.launch {
            repository.deleteStaffAccount(staffId)
                .onSuccess { showToast("Staff account removed") }
                .onFailure { showToast(it.message ?: "Could not remove account", isError = true) }
        }
    }

    // --- Navigation & Ledger Filters ---

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
        if (tab != AppTab.DASHBOARD) {
            _drilldown.value = DashboardDrilldown.None
        }
    }

    fun openDrilldown(target: DashboardDrilldown) {
        _drilldown.value = target
    }

    fun navigateBack(): Boolean {
        return when {
            _drilldown.value is DashboardDrilldown.ClassStudents -> {
                _drilldown.value = DashboardDrilldown.ClassBreakdownView
                true
            }
            _drilldown.value !is DashboardDrilldown.None -> {
                _drilldown.value = DashboardDrilldown.None
                true
            }
            _selectedTab.value != AppTab.DASHBOARD -> {
                _selectedTab.value = AppTab.DASHBOARD
                true
            }
            else -> false
        }
    }

    fun selectMonth(monthKey: String) {
        viewModelScope.launch { repository.setSelectedMonth(monthKey) }
    }

    fun updateDashboardSearch(query: String) { _dashboardSearch.value = query }
    fun updateLedgerSearch(query: String) { _ledgerSearch.value = query }
    fun updateLedgerClassFilter(cls: String) { _ledgerClassFilter.value = cls }
    fun updateLedgerBucketFilter(bucket: BucketCategory) { _ledgerBucketFilter.value = bucket }
    fun toggleShowOnlyCheckedOverdue(checkedOnly: Boolean) { _showOnlyCheckedOverdue.value = checkedOnly }
    fun updateOverdueClassFilter(cls: String) { _overdueClassFilter.value = cls }

    fun toggleRedListSelection(studentId: Long, selected: Boolean) {
        viewModelScope.launch { repository.toggleRedListSelection(studentId, selected) }
    }

    fun setAllRedListSelection(studentIds: List<Long>, selected: Boolean) {
        viewModelScope.launch { repository.setRedListSelectionBatch(studentIds, selected) }
    }

    fun startSendQueue(items: List<StudentLedgerSummary>) {
        val ids = items.filter { it.student.redListSelected }.map { it.student.id }
        if (ids.isEmpty()) {
            showToast("Check at least one overdue student to start the send queue", isError = true)
            return
        }
        _sendQueue.value = SendQueueState(
            isActive = true,
            queueStudentIds = ids,
            currentIndex = 0,
            sentIds = emptySet(),
            skippedIds = emptySet()
        )
    }

    fun markQueueItemSentAndAdvance() {
        val q = _sendQueue.value
        val currentId = q.queueStudentIds.getOrNull(q.currentIndex) ?: return
        _sendQueue.value = q.copy(
            sentIds = q.sentIds + currentId,
            currentIndex = (q.currentIndex + 1).coerceAtMost(q.queueStudentIds.size)
        )
    }

    fun skipQueueItemAndAdvance() {
        val q = _sendQueue.value
        val currentId = q.queueStudentIds.getOrNull(q.currentIndex) ?: return
        _sendQueue.value = q.copy(
            skippedIds = q.skippedIds + currentId,
            currentIndex = (q.currentIndex + 1).coerceAtMost(q.queueStudentIds.size)
        )
    }

    fun closeSendQueue() { _sendQueue.value = SendQueueState() }

    fun recordPayment(
        studentId: Long,
        monthKey: String,
        amount: Double,
        mode: String,
        receiptNo: String,
        note: String
    ) {
        if (amount <= 0.0) {
            showToast("Enter a valid payment amount", isError = true)
            return
        }
        viewModelScope.launch {
            repository.recordPayment(studentId, monthKey, amount, mode, receiptNo, note)
            showToast("Payment recorded & balances recalculated")
        }
    }

    fun deletePayment(paymentId: Long) {
        viewModelScope.launch {
            repository.deletePayment(paymentId)
            showToast("Payment removed & balances recalculated")
        }
    }

    fun addFeeOrFine(
        targetStudentIds: List<Long>,
        monthKey: String,
        title: String,
        amount: Double,
        category: String,
        dueDate: String
    ) {
        if (targetStudentIds.isEmpty() || amount <= 0.0 || title.isBlank()) {
            showToast("Fill in fee title, amount, and target student(s)", isError = true)
            return
        }
        viewModelScope.launch {
            repository.addFeeOrFine(targetStudentIds, monthKey, title, amount, category, dueDate)
            val suffix = if (targetStudentIds.size == 1) "1 student" else "${targetStudentIds.size} students"
            showToast("Added '$title' to $suffix")
        }
    }

    fun addStudent(
        name: String,
        parentName: String,
        mobile: String,
        className: String,
        section: String,
        rollNumber: String,
        payerType: String,
        monthlyFee: Double,
        admissionNumber: String = ""
    ) {
        if (name.isBlank() || className.isBlank() || monthlyFee <= 0.0) {
            showToast("Name, class, and monthly fee are required", isError = true)
            return
        }
        viewModelScope.launch {
            repository.addStudent(
                name, parentName, mobile, className, section, rollNumber, payerType, monthlyFee,
                uiState.value.settings.selectedMonth,
                admissionNumber = admissionNumber
            )
            showToast("Student '$name' added to $className-$section")
        }
    }

    fun updateStudent(
        existing: StudentEntity,
        name: String,
        parentName: String,
        mobile: String,
        className: String,
        section: String,
        rollNumber: String,
        admissionNumber: String,
        payerType: String,
        monthlyFee: Double
    ) {
        if (name.isBlank() || className.isBlank() || monthlyFee <= 0.0) {
            showToast("Name, class, and valid monthly fee are required", isError = true)
            return
        }
        viewModelScope.launch {
            repository.updateStudent(
                existing, name, parentName, mobile, className, section, rollNumber,
                admissionNumber, payerType, monthlyFee
            )
            showToast("Updated '$name'")
        }
    }

    fun deleteStudent(student: StudentEntity) {
        viewModelScope.launch {
            repository.deleteStudent(student.id)
            showToast("Removed '${student.name}'")
        }
    }

    fun updateFeeRecord(
        existing: FeeRecordEntity,
        title: String,
        amount: Double,
        category: String,
        dueDate: String
    ) {
        if (title.isBlank() || amount <= 0.0) {
            showToast("Enter valid fee title and amount", isError = true)
            return
        }
        viewModelScope.launch {
            repository.updateFeeRecord(existing, title, amount, category, dueDate)
            showToast("Fee charge updated")
        }
    }

    fun deleteFeeRecord(feeId: Long) {
        viewModelScope.launch {
            repository.deleteFeeRecord(feeId)
            showToast("Fee charge removed")
        }
    }

    fun saveSettings(schoolName: String, countryCode: String, gasUrl: String) {
        viewModelScope.launch {
            repository.saveSettings(schoolName, countryCode, gasUrl)
            showToast("Settings saved offline")
        }
    }

    fun saveSheetConnectionSettings(googleSheetUrl: String, autoSyncOnLogin: Boolean) {
        viewModelScope.launch {
            repository.saveSheetConnectionSettings(googleSheetUrl, autoSyncOnLogin)
            showToast("Connection settings saved")
        }
    }

    fun saveReminderPreferences(
        preferredWhatsAppApp: String,
        schoolWhatsAppNumber: String,
        startDay: Int = 5,
        endDay: Int = 10
    ) {
        viewModelScope.launch {
            repository.saveReminderPreferences(preferredWhatsAppApp, schoolWhatsAppNumber, startDay, endDay)
            val label = when (preferredWhatsAppApp.uppercase()) {
                AppSettingsEntity.WHATSAPP_BUSINESS -> "WhatsApp Business"
                AppSettingsEntity.WHATSAPP_PERSONAL -> "WhatsApp"
                else -> "Auto (prefers WhatsApp Business)"
            }
            showToast("Reminder settings saved • Send via $label")
        }
    }

    // --- Class & Section Workspace Actions ---

    fun addClassSection(className: String, section: String, defaultMonthlyFee: Double, teacher: String) {
        viewModelScope.launch {
            repository.addClassSection(className, section, defaultMonthlyFee, teacher)
                .onSuccess { showToast("Added $className-$section") }
                .onFailure { showToast(it.message ?: "Could not add class", isError = true) }
        }
    }

    fun updateClassSection(
        entity: ClassSectionEntity,
        applyFeeToExistingStudents: Boolean = false
    ) {
        viewModelScope.launch {
            repository.updateClassSection(entity, applyFeeToExistingStudents)
            val suffix = if (applyFeeToExistingStudents) " & student monthly fees" else ""
            showToast("Updated ${entity.className}-${entity.section}$suffix")
        }
    }

    fun deleteClassSection(id: Long, alsoDeleteStudents: Boolean = false) {
        viewModelScope.launch {
            repository.deleteClassSection(id, alsoDeleteStudents)
            showToast(if (alsoDeleteStudents) "Class section & its students removed" else "Class section removed")
        }
    }

    fun seedClassPreset(presetKey: String) {
        viewModelScope.launch {
            val count = repository.seedClassSectionPreset(presetKey)
            if (count > 0) showToast("Added $count class-section(s) ready for students")
            else showToast("Preset classes are already added")
        }
    }

    fun bulkAddStudents(
        className: String,
        section: String,
        defaultFee: Double,
        rows: List<FeeLedgerRepository.BulkStudentInput>
    ) {
        viewModelScope.launch {
            val count = repository.bulkAddStudents(
                className, section, defaultFee, rows, uiState.value.settings.selectedMonth
            )
            if (count > 0) {
                showToast("Added $count student(s) to $className-$section")
            } else {
                showToast("Enter at least one student name", isError = true)
            }
        }
    }

    // --- Easy Excel (.xlsx) / CSV / Google Sheet Smart Import & Export ---

    fun loadSampleDataReset() {
        viewModelScope.launch {
            repository.resetToSampleData()
            _drilldown.value = DashboardDrilldown.None
            showToast("Sample Indian school dataset loaded (24 students)")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllInstitutionData()
            _drilldown.value = DashboardDrilldown.None
            _dashboardSearch.value = ""
            _ledgerSearch.value = ""
            showToast("All classes, students, fees & payments cleared")
        }
    }

    fun exportCsvContent(classFilter: String): String {
        val list = uiState.value.stats.allSummaries.let { all ->
            if (classFilter == "All") all else all.filter { it.student.className == classFilter }
        }
        return CsvHelper.exportToCsv(list)
    }

    fun exportXlsxBytes(classFilter: String, isTemplate: Boolean = false): ByteArray {
        val list = uiState.value.stats.allSummaries.let { all ->
            if (classFilter == "All") all else all.filter { it.student.className == classFilter }
        }
        return XlsxHelper.buildXlsxBytes(list, isTemplate = isTemplate)
    }

    fun presentRawSheet(raw: RawSheetData) {
        _pendingRawSheet.value = raw
    }

    fun fetchGoogleSheet(sheetUrl: String) {
        viewModelScope.launch {
            _isFetchingSheet.value = true
            repository.saveSheetConnectionSettings(sheetUrl, uiState.value.settings.autoSyncOnLogin)
            GoogleSheetUrlHelper.fetchRawSheet(sheetUrl)
                .onSuccess { raw -> _pendingRawSheet.value = raw }
                .onFailure { showToast(it.message ?: "Could not fetch Google Sheet", isError = true) }
            _isFetchingSheet.value = false
        }
    }

    fun dismissRawSheet() { _pendingRawSheet.value = null }

    fun confirmMappedImport(
        raw: RawSheetData,
        mapping: ColumnMapping,
        defaultClass: String,
        defaultSection: String,
        defaultFee: Double
    ) {
        _pendingRawSheet.value = null
        val mapped = CsvHelper.applyColumnMapping(raw, mapping, defaultClass, defaultSection, defaultFee)
        if (mapped.validRows.isEmpty()) {
            showToast("No valid student rows found. Check the Name column mapping.", isError = true)
            return
        }
        viewModelScope.launch {
            val count = repository.importCsvRows(mapped.validRows, uiState.value.settings.selectedMonth)
            showToast("Transferred $count students from ${raw.sourceLabel}")
        }
    }

    // Admin Broadcast Console
    fun publishAdminUpdate(
        version: String,
        title: String,
        releaseNotes: String,
        forceUpdate: Boolean,
        bannerMessage: String
    ) {
        if (version.isBlank() || title.isBlank()) {
            showToast("Version and title are required", isError = true)
            return
        }
        viewModelScope.launch {
            repository.publishAdminUpdate(version, title, releaseNotes, forceUpdate, bannerMessage)
            showToast("Update v$version published to all users")
        }
    }

    fun dismissUpdateBanner(updateId: Long) {
        viewModelScope.launch { repository.dismissUpdateBanner(updateId) }
    }

    fun clearActiveUpdate() {
        viewModelScope.launch {
            repository.clearAllAdminUpdates()
            showToast("Active update banner cleared")
        }
    }

    // Google Apps Script Sync
    fun pushToGas(schoolName: String? = null, countryCode: String? = null, gasUrl: String? = null) {
        viewModelScope.launch {
            if (schoolName != null && countryCode != null && gasUrl != null) {
                repository.saveSettings(schoolName, countryCode, gasUrl)
            }
            _isSyncing.value = true
            val result = repository.syncPushToGas()
            _isSyncing.value = false
            result.onSuccess { showToast(it) }
                .onFailure { showToast("Push failed: ${it.message}", isError = true) }
        }
    }

    fun pullFromGas(schoolName: String? = null, countryCode: String? = null, gasUrl: String? = null) {
        viewModelScope.launch {
            if (schoolName != null && countryCode != null && gasUrl != null) {
                repository.saveSettings(schoolName, countryCode, gasUrl)
            }
            _isSyncing.value = true
            val result = repository.syncPullFromGas()
            _isSyncing.value = false
            result.onSuccess { showToast(it) }
                .onFailure { showToast("Pull failed: ${it.message}", isError = true) }
        }
    }

    fun showToast(message: String, isError: Boolean = false) {
        _snackbarMessage.value = message to isError
    }

    fun clearMessage() { _snackbarMessage.value = null }

    private data class CoreSnapshot(
        val students: List<com.example.data.StudentEntity>,
        val fees: List<com.example.data.FeeRecordEntity>,
        val payments: List<com.example.data.PaymentLogEntity>,
        val settings: AppSettingsEntity,
        val staff: List<StaffAccountEntity>
    )

    private data class MetaSnapshot(
        val latest: AdminUpdateEntity?,
        val history: List<AdminUpdateEntity>,
        val institutions: List<InstitutionEntity>,
        val syncing: Boolean,
        val ready: Boolean
    )
}

class FeeLedgerViewModelFactory(
    private val repository: FeeLedgerRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FeeLedgerViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return FeeLedgerViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
