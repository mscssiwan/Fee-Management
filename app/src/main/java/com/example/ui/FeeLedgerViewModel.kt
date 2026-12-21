package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AdminUpdateEntity
import com.example.data.AppSettingsEntity
import com.example.data.BucketCategory
import com.example.data.CsvHelper
import com.example.data.CsvImportResult
import com.example.data.FeeLedgerRepository
import com.example.data.LedgerCalculator
import com.example.data.MonthlyDashboardStats
import com.example.data.StudentLedgerSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    DASHBOARD("Dashboard"),
    LEDGER("Ledger"),
    OVERDUE("Overdue"),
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
    val latestUpdate: AdminUpdateEntity? = null,
    val updateHistory: List<AdminUpdateEntity> = emptyList(),
    val isSyncing: Boolean = false,
    val message: String? = null,
    val isErrorMessage: Boolean = false
)

class FeeLedgerViewModel(
    private val repository: FeeLedgerRepository
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(AppTab.DASHBOARD)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _drilldown = MutableStateFlow<DashboardDrilldown>(DashboardDrilldown.None)
    val drilldown: StateFlow<DashboardDrilldown> = _drilldown.asStateFlow()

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

    private val _isAdminUnlocked = MutableStateFlow(false)
    val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

    private val _pendingCsvPreview = MutableStateFlow<CsvImportResult?>(null)
    val pendingCsvPreview: StateFlow<CsvImportResult?> = _pendingCsvPreview.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    private val _isReady = MutableStateFlow(false)
    private val _snackbarMessage = MutableStateFlow<Pair<String, Boolean>?>(null) // message to isError

    val uiState: StateFlow<FeeLedgerUiState> = combine(
        repository.studentsFlow,
        repository.feeRecordsFlow,
        repository.paymentsFlow,
        repository.settingsFlow,
        repository.latestAdminUpdateFlow,
        repository.allAdminUpdatesFlow,
        _isSyncing,
        _isReady,
        _snackbarMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val students = values[0] as List<com.example.data.StudentEntity>
        @Suppress("UNCHECKED_CAST")
        val fees = values[1] as List<com.example.data.FeeRecordEntity>
        @Suppress("UNCHECKED_CAST")
        val payments = values[2] as List<com.example.data.PaymentLogEntity>
        val settings = values[3] as AppSettingsEntity
        val latestUpdate = values[4] as AdminUpdateEntity?
        @Suppress("UNCHECKED_CAST")
        val history = values[5] as List<AdminUpdateEntity>
        val syncing = values[6] as Boolean
        val ready = values[7] as Boolean
        @Suppress("UNCHECKED_CAST")
        val msgPair = values[8] as Pair<String, Boolean>?

        val stats = LedgerCalculator.compute(settings.selectedMonth, students, fees, payments)
        FeeLedgerUiState(
            isLoading = !ready,
            settings = settings,
            stats = stats,
            latestUpdate = latestUpdate,
            updateHistory = history,
            isSyncing = syncing,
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
            repository.ensureInitialized()
            _isReady.value = true
        }
    }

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
        viewModelScope.launch {
            repository.setSelectedMonth(monthKey)
        }
    }

    fun updateLedgerSearch(query: String) {
        _ledgerSearch.value = query
    }

    fun updateLedgerClassFilter(cls: String) {
        _ledgerClassFilter.value = cls
    }

    fun updateLedgerBucketFilter(bucket: BucketCategory) {
        _ledgerBucketFilter.value = bucket
    }

    fun toggleShowOnlyCheckedOverdue(checkedOnly: Boolean) {
        _showOnlyCheckedOverdue.value = checkedOnly
    }

    fun updateOverdueClassFilter(cls: String) {
        _overdueClassFilter.value = cls
    }

    fun toggleRedListSelection(studentId: Long, selected: Boolean) {
        viewModelScope.launch {
            repository.toggleRedListSelection(studentId, selected)
        }
    }

    fun setAllRedListSelection(studentIds: List<Long>, selected: Boolean) {
        viewModelScope.launch {
            repository.setRedListSelectionBatch(studentIds, selected)
        }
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

    fun closeSendQueue() {
        _sendQueue.value = SendQueueState()
    }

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
        monthlyFee: Double
    ) {
        if (name.isBlank() || className.isBlank() || monthlyFee <= 0.0) {
            showToast("Name, class, and monthly fee are required", isError = true)
            return
        }
        viewModelScope.launch {
            repository.addStudent(
                name, parentName, mobile, className, section, rollNumber, payerType, monthlyFee,
                uiState.value.settings.selectedMonth
            )
            showToast("Student '$name' added to ledger")
        }
    }

    fun saveSettings(schoolName: String, countryCode: String, gasUrl: String) {
        viewModelScope.launch {
            repository.saveSettings(schoolName, countryCode, gasUrl)
            showToast("Settings saved offline")
        }
    }

    fun loadSampleDataReset() {
        viewModelScope.launch {
            repository.resetToSampleData()
            _drilldown.value = DashboardDrilldown.None
            showToast("Sample Indian school dataset loaded (24 students)")
        }
    }

    fun exportCsvContent(classFilter: String): String {
        val list = uiState.value.stats.allSummaries.let { all ->
            if (classFilter == "All") all else all.filter { it.student.className == classFilter }
        }
        return CsvHelper.exportToCsv(list)
    }

    fun prepareCsvImport(rawCsv: String) {
        val parsed = CsvHelper.parseCsv(rawCsv)
        _pendingCsvPreview.value = parsed
    }

    fun confirmCsvImport() {
        val preview = _pendingCsvPreview.value ?: return
        _pendingCsvPreview.value = null
        if (preview.validRows.isEmpty()) {
            showToast("No valid rows to import", isError = true)
            return
        }
        viewModelScope.launch {
            val count = repository.importCsvRows(preview.validRows, uiState.value.settings.selectedMonth)
            showToast("Imported $count student records from CSV")
        }
    }

    fun dismissCsvPreview() {
        _pendingCsvPreview.value = null
    }

    // Admin Update Broadcast System
    fun setupAdminPin(newPin: String) {
        if (newPin.trim().length < 4) {
            showToast("Admin PIN/Token must be at least 4 characters", isError = true)
            return
        }
        viewModelScope.launch {
            repository.configureAdminPin(newPin)
            _isAdminUnlocked.value = true
            showToast("Admin PIN configured & session unlocked")
        }
    }

    fun unlockAdmin(pin: String) {
        viewModelScope.launch {
            val ok = repository.verifyAdminPin(pin)
            if (ok) {
                _isAdminUnlocked.value = true
                showToast("Admin console unlocked")
            } else {
                showToast("Incorrect PIN / token", isError = true)
            }
        }
    }

    fun lockAdmin() {
        _isAdminUnlocked.value = false
    }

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
        viewModelScope.launch {
            repository.dismissUpdateBanner(updateId)
        }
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

    fun clearMessage() {
        _snackbarMessage.value = null
    }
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
