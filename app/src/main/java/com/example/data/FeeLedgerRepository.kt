package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FeeLedgerRepository(
    private val dao: FeeLedgerDao,
    private val gasSyncService: GasSyncService = GasSyncService()
) {
    val studentsFlow: Flow<List<StudentEntity>> = dao.observeAllStudents()
    val feeRecordsFlow: Flow<List<FeeRecordEntity>> = dao.observeAllFeeRecords()
    val paymentsFlow: Flow<List<PaymentLogEntity>> = dao.observeAllPayments()
    val settingsFlow: Flow<AppSettingsEntity> = dao.observeSettings().map { it ?: AppSettingsEntity() }
    val latestAdminUpdateFlow: Flow<AdminUpdateEntity?> = dao.observeLatestAdminUpdate()
    val allAdminUpdatesFlow: Flow<List<AdminUpdateEntity>> = dao.observeAllAdminUpdates()

    suspend fun ensureInitialized() {
        val settings = dao.getSettingsOnce()
        val count = dao.countStudents()
        if (settings == null || (!settings.sampleInitialized && count == 0)) {
            SampleDataProvider.populateDatabase(dao)
        }
    }

    suspend fun resetToSampleData() {
        dao.clearPayments()
        dao.clearFeeRecords()
        dao.clearStudents()
        SampleDataProvider.populateDatabase(dao)
    }

    suspend fun setSelectedMonth(monthKey: String) {
        val current = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(current.copy(selectedMonth = monthKey))
    }

    suspend fun saveSettings(schoolName: String, countryCode: String, gasUrl: String) {
        val current = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(
            current.copy(
                schoolName = schoolName.trim().ifBlank { current.schoolName },
                defaultCountryCode = countryCode.filter { it.isDigit() }.ifBlank { "91" },
                gasWebAppUrl = gasUrl.trim()
            )
        )
    }

    suspend fun configureAdminPin(newPin: String) {
        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hashPin(newPin.trim(), salt)
        val current = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(current.copy(adminPinSalt = salt, adminPinHash = hash))
    }

    suspend fun verifyAdminPin(pin: String): Boolean {
        val current = dao.getSettingsOnce() ?: return false
        return PinHasher.verify(pin.trim(), current.adminPinSalt, current.adminPinHash)
    }

    suspend fun toggleRedListSelection(studentId: Long, selected: Boolean) {
        dao.updateRedListSelection(studentId, selected)
    }

    suspend fun setRedListSelectionBatch(studentIds: List<Long>, selected: Boolean) {
        if (studentIds.isNotEmpty()) {
            dao.updateRedListSelectionBatch(studentIds, selected)
        }
    }

    suspend fun recordPayment(
        studentId: Long,
        monthKey: String,
        amount: Double,
        mode: String,
        receiptNo: String,
        note: String
    ): Long {
        val cleanReceipt = receiptNo.trim().ifBlank {
            "RCP-${System.currentTimeMillis() % 100000}"
        }
        return dao.insertPayment(
            PaymentLogEntity(
                studentId = studentId,
                monthKey = monthKey,
                amount = amount,
                mode = mode,
                receiptNo = cleanReceipt,
                referenceNote = note.trim(),
                paidDate = System.currentTimeMillis()
            )
        )
    }

    suspend fun deletePayment(paymentId: Long) {
        dao.deletePayment(paymentId)
    }

    suspend fun addStudent(
        name: String,
        parentName: String,
        mobile: String,
        className: String,
        section: String,
        rollNumber: String,
        payerType: String,
        monthlyFee: Double,
        monthKey: String
    ): Long {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val id = dao.insertStudent(
            StudentEntity(
                name = name.trim(),
                parentName = parentName.trim(),
                mobileNumber = mobile.filter { it.isDigit() },
                countryCode = settings.defaultCountryCode,
                className = className.trim(),
                section = section.trim().uppercase().ifBlank { "A" },
                rollNumber = rollNumber.trim(),
                payerType = payerType,
                redListSelected = true,
                monthlyFee = monthlyFee
            )
        )
        dao.insertFeeRecord(
            FeeRecordEntity(
                studentId = id,
                monthKey = monthKey,
                title = "Monthly Tuition Fee",
                amount = monthlyFee,
                category = "TUITION",
                dueDate = "$monthKey-10"
            )
        )
        return id
    }

    suspend fun addFeeOrFine(
        targetStudentIds: List<Long>,
        monthKey: String,
        title: String,
        amount: Double,
        category: String,
        dueDate: String
    ) {
        val records = targetStudentIds.map { sid ->
            FeeRecordEntity(
                studentId = sid,
                monthKey = monthKey,
                title = title.trim(),
                amount = amount,
                category = category,
                dueDate = dueDate.ifBlank { "$monthKey-15" }
            )
        }
        dao.insertFeeRecords(records)
    }

    suspend fun importCsvRows(rows: List<CsvImportRow>, monthKey: String): Int {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val existing = dao.getAllStudentsOnce()
        val byKey = existing.associateBy {
            "${it.className.lowercase()}|${it.section.lowercase()}|${it.rollNumber.lowercase()}|${it.name.lowercase()}"
        }.toMutableMap()

        var importedCount = 0
        rows.forEach { row ->
            val key = "${row.className.lowercase()}|${row.section.lowercase()}|${row.rollNumber.lowercase()}|${row.name.lowercase()}"
            val matched = byKey[key]
            val studentId = if (matched != null) {
                dao.updateStudent(
                    matched.copy(
                        parentName = row.parentName,
                        mobileNumber = row.mobileNumber,
                        payerType = row.payerType,
                        monthlyFee = row.monthlyFee
                    )
                )
                matched.id
            } else {
                val created = StudentEntity(
                    name = row.name,
                    parentName = row.parentName,
                    mobileNumber = row.mobileNumber,
                    countryCode = settings.defaultCountryCode,
                    className = row.className,
                    section = row.section,
                    rollNumber = row.rollNumber,
                    payerType = row.payerType,
                    redListSelected = true,
                    monthlyFee = row.monthlyFee
                )
                val newId = dao.insertStudent(created)
                byKey[key] = created.copy(id = newId)
                // Add initial fee record for the month
                dao.insertFeeRecord(
                    FeeRecordEntity(
                        studentId = newId,
                        monthKey = monthKey,
                        title = "Monthly Tuition Fee",
                        amount = row.monthlyFee,
                        category = "TUITION",
                        dueDate = "$monthKey-10"
                    )
                )
                newId
            }

            if (row.paidAmount > 0.0 && matched == null) {
                dao.insertPayment(
                    PaymentLogEntity(
                        studentId = studentId,
                        monthKey = monthKey,
                        amount = row.paidAmount,
                        mode = "CASH",
                        receiptNo = "CSV-${importedCount + 101}",
                        referenceNote = "Imported from CSV"
                    )
                )
            }
            importedCount++
        }
        return importedCount
    }

    suspend fun publishAdminUpdate(
        version: String,
        title: String,
        releaseNotes: String,
        forceUpdate: Boolean,
        bannerMessage: String
    ) {
        dao.deactivateAllUpdates()
        dao.insertAdminUpdate(
            AdminUpdateEntity(
                version = version.trim(),
                title = title.trim(),
                releaseNotes = releaseNotes.trim(),
                forceUpdate = forceUpdate,
                bannerMessage = bannerMessage.trim(),
                isActive = true,
                isDismissed = false,
                publishedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun dismissUpdateBanner(updateId: Long) {
        dao.dismissAdminUpdate(updateId)
    }

    suspend fun clearAllAdminUpdates() {
        dao.deactivateAllUpdates()
    }

    suspend fun syncPushToGas(): Result<String> {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        if (settings.gasWebAppUrl.isBlank()) {
            return Result.failure(IllegalStateException("Configure a Google Apps Script URL in Settings first"))
        }
        val students = dao.getAllStudentsOnce()
        val fees = dao.getAllFeeRecordsOnce()
        val payments = dao.getAllPaymentsOnce()
        val latestUpdate = dao.getLatestAdminUpdateOnce()
        val result = gasSyncService.pushToGas(
            settings.gasWebAppUrl, settings, students, fees, payments, latestUpdate
        )
        if (result.isSuccess) {
            dao.upsertSettings(settings.copy(lastSyncAt = System.currentTimeMillis()))
        }
        return result
    }

    suspend fun syncPullFromGas(): Result<String> {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        if (settings.gasWebAppUrl.isBlank()) {
            return Result.failure(IllegalStateException("Configure a Google Apps Script URL in Settings first"))
        }
        val result = gasSyncService.pullFromGas(settings.gasWebAppUrl)
        return result.map { payload ->
            if (payload.students.isNotEmpty()) {
                dao.clearPayments()
                dao.clearFeeRecords()
                dao.clearStudents()
                dao.insertStudents(payload.students)
                dao.insertFeeRecords(payload.feeRecords)
                dao.insertPayments(payload.payments)
            }
            if (payload.latestUpdate != null) {
                dao.deactivateAllUpdates()
                dao.insertAdminUpdate(payload.latestUpdate)
            }
            dao.upsertSettings(
                settings.copy(
                    schoolName = payload.schoolName ?: settings.schoolName,
                    lastSyncAt = System.currentTimeMillis(),
                    sampleInitialized = true
                )
            )
            "Pulled ${payload.students.size} students & ${payload.payments.size} payments"
        }
    }
}
