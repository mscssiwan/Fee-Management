package com.example.data

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
class FeeLedgerRepository(
    private val dao: FeeLedgerDao,
    private val gasSyncService: GasSyncService = GasSyncService(),
    private val sheetsService: GoogleSheetsApiService = GoogleSheetsApiService()
) {
    val settingsFlow: Flow<AppSettingsEntity> = dao.observeSettings().map { it ?: AppSettingsEntity() }
    val allInstitutionsFlow: Flow<List<InstitutionEntity>> = dao.observeAllInstitutions()
    val latestAdminUpdateFlow: Flow<AdminUpdateEntity?> = dao.observeLatestAdminUpdate()
    val allAdminUpdatesFlow: Flow<List<AdminUpdateEntity>> = dao.observeAllAdminUpdates()

    val studentsFlow: Flow<List<StudentEntity>> = settingsFlow
        .map { it.activeInstitutionId }
        .flatMapLatest { instId ->
            if (instId <= 0L) flowOf(emptyList()) else dao.observeStudentsByInstitution(instId)
        }

    val feeRecordsFlow: Flow<List<FeeRecordEntity>> = settingsFlow
        .map { it.activeInstitutionId }
        .flatMapLatest { instId ->
            if (instId <= 0L) flowOf(emptyList()) else dao.observeFeeRecordsByInstitution(instId)
        }

    val paymentsFlow: Flow<List<PaymentLogEntity>> = settingsFlow
        .map { it.activeInstitutionId }
        .flatMapLatest { instId ->
            if (instId <= 0L) flowOf(emptyList()) else dao.observePaymentsByInstitution(instId)
        }

    val staffFlow: Flow<List<StaffAccountEntity>> = settingsFlow
        .map { it.activeInstitutionId }
        .flatMapLatest { instId ->
            if (instId <= 0L) flowOf(emptyList()) else dao.observeStaffForInstitution(instId)
        }

    val classSectionsFlow: Flow<List<ClassSectionEntity>> = settingsFlow
        .map { it.activeInstitutionId }
        .flatMapLatest { instId ->
            if (instId <= 0L) flowOf(emptyList()) else dao.observeClassSectionsByInstitution(instId)
        }

    suspend fun ensureInitialized() {
        val settings = dao.getSettingsOnce()
        if (dao.getInstitutionById(AppSettingsEntity.DEMO_INSTITUTION_ID) == null) {
            dao.upsertInstitution(
                InstitutionEntity(
                    id = AppSettingsEntity.DEMO_INSTITUTION_ID,
                    institutionName = "My School",
                    institutionCode = "SCHOOL1",
                    email = "admin@school.local",
                    mobile = "",
                    adminUserId = "demo_admin",
                    adminPasswordHash = "",
                    adminPasswordSalt = "",
                    recoveryQuestion = "Sign up a new institution to enable Admin password login & recovery",
                    recoveryAnswerHash = "",
                    recoveryAnswerSalt = ""
                )
            )
        }
        if (settings == null) {
            dao.upsertSettings(
                AppSettingsEntity(
                    id = 1,
                    schoolName = "My School",
                    selectedMonth = currentMonthKey(),
                    sampleInitialized = true
                )
            )
        } else if (!settings.sampleInitialized) {
            dao.upsertSettings(settings.copy(sampleInitialized = true))
        }
    }

    private fun currentMonthKey(): String {
        val cal = java.util.Calendar.getInstance()
        val y = cal.get(java.util.Calendar.YEAR)
        val m = cal.get(java.util.Calendar.MONTH) + 1
        return String.format(java.util.Locale.ENGLISH, "%04d-%02d", y, m)
    }

    // --- Institution Auth (Sign Up, Sign In, Forgot Password, Demo, Sign Out) ---

    suspend fun registerInstitution(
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
    ): Result<InstitutionEntity> {
        val cleanName = institutionName.trim()
        val cleanCode = institutionCode.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        val cleanEmail = email.trim().lowercase()
        val cleanMobile = mobile.filter { it.isDigit() }
        val cleanUserId = adminUserId.trim().lowercase()
        val cleanQuestion = recoveryQuestion.trim()
        val cleanAnswer = recoveryAnswer.trim().lowercase()
        val cleanLogoPath = logoPath.trim()

        if (cleanName.isBlank() || cleanCode.length < 3) {
            return Result.failure(IllegalArgumentException("Enter valid institution name & code (min 3 chars)"))
        }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Enter a valid admin email address"))
        }
        if (cleanUserId.length < 3) {
            return Result.failure(IllegalArgumentException("Admin User ID must be at least 3 characters"))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters"))
        }
        if (cleanQuestion.isBlank() || cleanAnswer.length < 2) {
            return Result.failure(IllegalArgumentException("Add a recovery question and answer for Forgot Password"))
        }
        if (dao.getInstitutionByCode(cleanCode) != null) {
            return Result.failure(IllegalStateException("Institution code '$cleanCode' is already registered"))
        }
        if (dao.getInstitutionByEmail(cleanEmail) != null) {
            return Result.failure(IllegalStateException("Email '$cleanEmail' is already registered"))
        }

        val pwSalt = PinHasher.generateSalt()
        val pwHash = PinHasher.hashPin(password, pwSalt)
        val ansSalt = PinHasher.generateSalt()
        val ansHash = PinHasher.hashPin(cleanAnswer, ansSalt)

        val entity = InstitutionEntity(
            institutionName = cleanName,
            institutionCode = cleanCode,
            email = cleanEmail,
            mobile = cleanMobile,
            adminUserId = cleanUserId,
            adminPasswordHash = pwHash,
            adminPasswordSalt = pwSalt,
            recoveryQuestion = cleanQuestion,
            recoveryAnswerHash = ansHash,
            recoveryAnswerSalt = ansSalt,
            logoPath = cleanLogoPath
        )
        val newId = dao.insertInstitution(entity)
        val created = entity.copy(id = newId)

        if (seedSampleData) {
            SampleDataProvider.populateDatabase(dao, newId)
        }

        val currentSettings = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(
            currentSettings.copy(
                id = 1,
                schoolName = cleanName,
                activeInstitutionId = newId,
                activeUserRole = AppSettingsEntity.ROLE_ADMIN,
                activeUserId = cleanUserId,
                activeUserName = "$cleanName (Admin)",
                activeLogoPath = cleanLogoPath,
                activeGoogleSpreadsheetId = "",
                activeGoogleEmail = "",
                sampleInitialized = true
            )
        )
        return Result.success(created)
    }

    suspend fun signIn(
        institutionCode: String,
        userIdOrEmail: String,
        password: String
    ): Result<String> {
        val cleanCode = institutionCode.trim().uppercase()
        val cleanUser = userIdOrEmail.trim().lowercase()
        if (cleanUser.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter User ID / Email and password"))
        }

        val institution = if (cleanCode.isNotBlank()) {
            dao.getInstitutionByCode(cleanCode)
        } else {
            dao.findInstitutionByAdminLogin(cleanUser)
        } ?: return Result.failure(IllegalArgumentException("Institution not found. Check School Code or Sign Up."))

        // 1. Check School Admin credentials
        val isAdminLogin = cleanUser == institution.adminUserId.lowercase() ||
            cleanUser == institution.email.lowercase()
        if (isAdminLogin && institution.adminPasswordHash.isNotBlank()) {
            if (PinHasher.verify(password, institution.adminPasswordSalt, institution.adminPasswordHash)) {
                val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
                dao.upsertSettings(
                    settings.copy(
                        schoolName = institution.institutionName,
                        activeInstitutionId = institution.id,
                        activeUserRole = AppSettingsEntity.ROLE_ADMIN,
                        activeUserId = institution.adminUserId,
                        activeUserName = "School Admin",
                        activeLogoPath = institution.logoPath,
                        activeGoogleSpreadsheetId = institution.googleSpreadsheetId,
                        activeGoogleEmail = if (institution.authProvider == "GOOGLE") institution.email else "",
                        googleSheetUrl = institution.googleSheetUrl.ifBlank { settings.googleSheetUrl }
                    )
                )
                return Result.success("Signed in as School Admin • ${institution.institutionName}")
            } else {
                return Result.failure(IllegalArgumentException("Incorrect password for School Admin"))
            }
        }

        // 2. Check Principal / Cashier staff credentials under that institution
        val staff = dao.getStaffByUserId(institution.id, cleanUser)
            ?: return Result.failure(IllegalArgumentException("Invalid User ID or School Code"))

        if (!staff.isActive) {
            return Result.failure(IllegalStateException("This ${staff.role.lowercase()} account is disabled. Contact School Admin."))
        }
        if (!PinHasher.verify(password, staff.passwordSalt, staff.passwordHash)) {
            return Result.failure(IllegalArgumentException("Incorrect password"))
        }

        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(
            settings.copy(
                schoolName = institution.institutionName,
                activeInstitutionId = institution.id,
                activeUserRole = staff.role,
                activeUserId = staff.userId,
                activeUserName = staff.fullName,
                activeLogoPath = institution.logoPath,
                activeGoogleSpreadsheetId = institution.googleSpreadsheetId,
                activeGoogleEmail = if (institution.authProvider == "GOOGLE") institution.email else "",
                googleSheetUrl = institution.googleSheetUrl.ifBlank { settings.googleSheetUrl }
            )
        )
        return Result.success("Signed in as ${staff.fullName} (${staff.role})")
    }

    /**
     * Sign up or sign in using a verified Gmail OAuth access token.
     * Automatically finds or creates a private Google Sheet inside the user's own Drive
     * so every school's data stays strictly isolated.
     */
    suspend fun signInOrRegisterWithGoogle(accessToken: String): Result<String> {
        val profile = sheetsService.fetchUserInfo(accessToken).getOrElse {
            return Result.failure(it)
        }
        val email = profile.email.trim().lowercase()
        var institution = dao.getInstitutionByEmail(email)
        val isNewAccount = institution == null

        if (institution == null) {
            val baseSchoolName = "${profile.displayName}'s School"
            val alphaPrefix = profile.displayName.uppercase().replace(Regex("[^A-Z0-9]"), "").take(4).ifBlank { "SCH" }
            var candidateCode = "$alphaPrefix${(100..999).random()}"
            var guard = 0
            while (dao.getInstitutionByCode(candidateCode) != null && guard < 20) {
                candidateCode = "$alphaPrefix${(1000..9999).random()}"
                guard++
            }
            val newInst = InstitutionEntity(
                institutionName = baseSchoolName,
                institutionCode = candidateCode,
                email = email,
                mobile = "",
                adminUserId = email,
                adminPasswordHash = "",
                adminPasswordSalt = "",
                recoveryQuestion = "",
                recoveryAnswerHash = "",
                recoveryAnswerSalt = "",
                logoPath = "",
                authProvider = "GOOGLE"
            )
            val newId = dao.insertInstitution(newInst)
            institution = newInst.copy(id = newId)
        }

        val sheetInfo = sheetsService.findOrCreateSchoolSpreadsheet(
            accessToken = accessToken,
            schoolName = institution.institutionName,
            ownerEmail = email
        ).getOrElse {
            return Result.failure(it)
        }

        val updatedInst = institution.copy(
            authProvider = "GOOGLE",
            googleSpreadsheetId = sheetInfo.spreadsheetId,
            googleSheetUrl = sheetInfo.spreadsheetUrl
        )
        dao.updateInstitution(updatedInst)

        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(
            settings.copy(
                schoolName = updatedInst.institutionName,
                activeInstitutionId = updatedInst.id,
                activeUserRole = AppSettingsEntity.ROLE_ADMIN,
                activeUserId = email,
                activeUserName = profile.displayName,
                activeLogoPath = updatedInst.logoPath,
                activeGoogleSpreadsheetId = sheetInfo.spreadsheetId,
                activeGoogleEmail = email,
                googleSheetUrl = sheetInfo.spreadsheetUrl,
                autoSyncOnLogin = true,
                sampleInitialized = true
            )
        )

        // If reconnecting an existing Google Sheet into an empty local database, pull data automatically
        val localCount = dao.countStudentsForInstitution(updatedInst.id)
        if (!sheetInfo.wasCreatedNew && localCount == 0) {
            val pullRes = syncPullFromGoogleSheet(accessToken)
            if (pullRes.isSuccess) {
                return Result.success("Signed in with Gmail & restored data from your private Google Sheet")
            }
        }

        return if (sheetInfo.wasCreatedNew || isNewAccount) {
            Result.success("Signed in with Gmail! Private Google Sheet created: ${sheetInfo.title}")
        } else {
            Result.success("Signed in with Gmail & reconnected your private Google Sheet")
        }
    }

    suspend fun syncPushToGoogleSheet(accessToken: String): Result<String> {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val instId = settings.activeInstitutionId
        val sheetId = settings.activeGoogleSpreadsheetId
        if (instId <= 0L || sheetId.isBlank()) {
            return Result.failure(IllegalStateException("Sign in with Gmail first to connect your private Google Sheet"))
        }
        val inst = dao.getInstitutionById(instId)
            ?: return Result.failure(IllegalStateException("Institution record not found"))
        val classes = dao.getAllClassSectionsOnce().filter { it.institutionId == instId }
        val students = dao.getStudentsByInstitutionOnce(instId)
        val fees = dao.getAllFeeRecordsOnce().filter { it.institutionId == instId }
        val payments = dao.getAllPaymentsOnce().filter { it.institutionId == instId }
        val res = sheetsService.pushAllToSheet(accessToken, sheetId, inst, classes, students, fees, payments)
        if (res.isSuccess) {
            dao.upsertSettings(settings.copy(lastSyncAt = System.currentTimeMillis()))
        }
        return res
    }

    suspend fun syncPullFromGoogleSheet(accessToken: String): Result<String> {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val instId = settings.activeInstitutionId
        val sheetId = settings.activeGoogleSpreadsheetId
        if (instId <= 0L || sheetId.isBlank()) {
            return Result.failure(IllegalStateException("Sign in with Gmail first to connect your private Google Sheet"))
        }
        val pulled = sheetsService.pullAllFromSheet(accessToken, sheetId, instId, settings.defaultCountryCode)
            .getOrElse { return Result.failure(it) }

        if (pulled.classSections.isNotEmpty()) {
            dao.insertClassSections(pulled.classSections)
        }
        if (pulled.students.isNotEmpty()) {
            dao.clearPaymentsForInstitution(instId)
            dao.clearFeeRecordsForInstitution(instId)
            dao.clearStudentsForInstitution(instId)

            val tempIdToRealId = mutableMapOf<Long, Long>()
            pulled.students.forEachIndexed { idx, st ->
                val tempId = (idx + 1).toLong()
                val realId = dao.insertStudent(st.copy(id = 0, institutionId = instId))
                tempIdToRealId[tempId] = realId
            }

            val remappedFees = pulled.feeRecords.mapNotNull { fee ->
                val realSid = tempIdToRealId[fee.studentId] ?: return@mapNotNull null
                fee.copy(id = 0, institutionId = instId, studentId = realSid)
            }
            if (remappedFees.isNotEmpty()) {
                dao.insertFeeRecords(remappedFees)
            }

            val remappedPayments = pulled.payments.mapNotNull { pay ->
                val realSid = tempIdToRealId[pay.studentId] ?: return@mapNotNull null
                pay.copy(id = 0, institutionId = instId, studentId = realSid)
            }
            if (remappedPayments.isNotEmpty()) {
                dao.insertPayments(remappedPayments)
            }
        }

        val updatedSchoolName = pulled.schoolName ?: settings.schoolName
        dao.upsertSettings(
            settings.copy(
                schoolName = updatedSchoolName,
                lastSyncAt = System.currentTimeMillis()
            )
        )
        return Result.success("Synced ${pulled.students.size} students & ${pulled.payments.size} payments from your private Google Sheet")
    }

    suspend fun enterDemoWorkspace() {
        ensureInitialized()
        val demoInst = dao.getInstitutionById(AppSettingsEntity.DEMO_INSTITUTION_ID)
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(
            settings.copy(
                schoolName = demoInst?.institutionName ?: "My School",
                activeInstitutionId = AppSettingsEntity.DEMO_INSTITUTION_ID,
                activeUserRole = AppSettingsEntity.ROLE_ADMIN,
                activeUserId = "admin",
                activeUserName = "School Admin",
                activeLogoPath = demoInst?.logoPath.orEmpty(),
                activeGoogleSpreadsheetId = "",
                activeGoogleEmail = ""
            )
        )
    }

    suspend fun signOut() {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(
            settings.copy(
                activeInstitutionId = 0L,
                activeUserRole = "",
                activeUserId = "",
                activeUserName = "",
                activeLogoPath = "",
                activeGoogleSpreadsheetId = "",
                activeGoogleEmail = ""
            )
        )
    }

    suspend fun updateActiveInstitutionLogo(logoPath: String) {
        val cleanPath = logoPath.trim()
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        if (settings.activeInstitutionId > 0L) {
            val inst = dao.getInstitutionById(settings.activeInstitutionId)
            if (inst != null) {
                dao.updateInstitution(inst.copy(logoPath = cleanPath))
            }
        }
        dao.upsertSettings(settings.copy(activeLogoPath = cleanPath))
    }

    suspend fun findRecoveryInstitution(identifier: String): Result<InstitutionEntity> {
        val clean = identifier.trim()
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter Institution Code, Email, or Admin User ID"))
        }
        val inst = dao.findInstitutionForRecovery(clean)
            ?: return Result.failure(IllegalArgumentException("No matching institution found"))
        if (inst.recoveryAnswerHash.isBlank()) {
            return Result.failure(IllegalStateException("Password recovery is only enabled for registered institutions (not the demo workspace)."))
        }
        return Result.success(inst)
    }

    suspend fun resetAdminPasswordWithRecovery(
        institutionId: Long,
        recoveryAnswer: String,
        newPassword: String
    ): Result<String> {
        val inst = dao.getInstitutionById(institutionId)
            ?: return Result.failure(IllegalArgumentException("Institution not found"))
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("New password must be at least 6 characters"))
        }
        val answerOk = PinHasher.verify(
            recoveryAnswer.trim().lowercase(),
            inst.recoveryAnswerSalt,
            inst.recoveryAnswerHash
        )
        if (!answerOk) {
            return Result.failure(IllegalArgumentException("Security answer did not match"))
        }
        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hashPin(newPassword, salt)
        dao.updateInstitution(inst.copy(adminPasswordSalt = salt, adminPasswordHash = hash))
        return Result.success("Password updated for ${inst.institutionName}. You can Sign In now.")
    }

    // --- School Admin Staff Management (Principal & Cashier) ---

    private suspend fun requireAdminRole(): Result<AppSettingsEntity> {
        val s = dao.getSettingsOnce() ?: AppSettingsEntity()
        if (s.activeInstitutionId <= 0L) {
            return Result.failure(IllegalStateException("Please sign in first"))
        }
        if (s.activeUserRole != AppSettingsEntity.ROLE_ADMIN) {
            return Result.failure(IllegalStateException("Only School Admin can manage Principal and Cashier accounts"))
        }
        return Result.success(s)
    }

    suspend fun createStaffAccount(
        fullName: String,
        role: String,
        userId: String,
        password: String
    ): Result<StaffAccountEntity> {
        val settings = requireAdminRole().getOrElse { return Result.failure(it) }
        val cleanName = fullName.trim()
        val cleanUserId = userId.trim().lowercase()
        val normalizedRole = if (role.uppercase() == AppSettingsEntity.ROLE_PRINCIPAL) {
            AppSettingsEntity.ROLE_PRINCIPAL
        } else {
            AppSettingsEntity.ROLE_CASHIER
        }

        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Enter full name"))
        if (cleanUserId.length < 3) return Result.failure(IllegalArgumentException("User ID must be at least 3 characters"))
        if (password.length < 6) return Result.failure(IllegalArgumentException("Password must be at least 6 characters"))

        val inst = dao.getInstitutionById(settings.activeInstitutionId)
        if (inst != null && cleanUserId == inst.adminUserId.lowercase()) {
            return Result.failure(IllegalStateException("User ID '$cleanUserId' conflicts with School Admin ID"))
        }
        if (dao.getStaffByUserId(settings.activeInstitutionId, cleanUserId) != null) {
            return Result.failure(IllegalStateException("User ID '$cleanUserId' already exists in this institution"))
        }

        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hashPin(password, salt)
        val staff = StaffAccountEntity(
            institutionId = settings.activeInstitutionId,
            fullName = cleanName,
            role = normalizedRole,
            userId = cleanUserId,
            passwordHash = hash,
            passwordSalt = salt,
            isActive = true
        )
        val id = dao.insertStaff(staff)
        return Result.success(staff.copy(id = id))
    }

    suspend fun toggleStaffActive(staffId: Long, isActive: Boolean): Result<Unit> {
        val settings = requireAdminRole().getOrElse { return Result.failure(it) }
        dao.updateStaffActive(staffId, settings.activeInstitutionId, isActive)
        return Result.success(Unit)
    }

    suspend fun resetStaffPassword(staffId: Long, newPassword: String): Result<Unit> {
        val settings = requireAdminRole().getOrElse { return Result.failure(it) }
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("New password must be at least 6 characters"))
        }
        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hashPin(newPassword, salt)
        dao.updateStaffPassword(staffId, settings.activeInstitutionId, hash, salt)
        return Result.success(Unit)
    }

    suspend fun deleteStaffAccount(staffId: Long): Result<Unit> {
        val settings = requireAdminRole().getOrElse { return Result.failure(it) }
        dao.deleteStaff(staffId, settings.activeInstitutionId)
        return Result.success(Unit)
    }

    // --- Ledger & Fee Management (scoped to activeInstitutionId) ---

    suspend fun resetToSampleData() {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val instId = settings.activeInstitutionId.takeIf { it > 0L } ?: AppSettingsEntity.DEMO_INSTITUTION_ID
        dao.clearPaymentsForInstitution(instId)
        dao.clearFeeRecordsForInstitution(instId)
        dao.clearStudentsForInstitution(instId)
        SampleDataProvider.populateDatabase(dao, instId)
    }

    suspend fun clearAllInstitutionData() {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val instId = settings.activeInstitutionId.takeIf { it > 0L } ?: AppSettingsEntity.DEMO_INSTITUTION_ID
        dao.clearPaymentsForInstitution(instId)
        dao.clearFeeRecordsForInstitution(instId)
        dao.clearStudentsForInstitution(instId)
        dao.clearClassSectionsForInstitution(instId)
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

    suspend fun saveSheetConnectionSettings(googleSheetUrl: String, autoSyncOnLogin: Boolean) {
        val current = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(
            current.copy(
                googleSheetUrl = googleSheetUrl.trim(),
                autoSyncOnLogin = autoSyncOnLogin
            )
        )
    }

    suspend fun setAutoSyncOnLogin(enabled: Boolean) {
        val current = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(current.copy(autoSyncOnLogin = enabled))
    }

    suspend fun saveReminderPreferences(
        preferredWhatsAppApp: String,
        schoolWhatsAppNumber: String,
        startDay: Int,
        endDay: Int
    ) {
        val current = dao.getSettingsOnce() ?: AppSettingsEntity()
        val safeStart = startDay.coerceIn(1, 28)
        val safeEnd = endDay.coerceIn(safeStart, 31)
        dao.upsertSettings(
            current.copy(
                preferredWhatsAppApp = preferredWhatsAppApp.uppercase().ifBlank { AppSettingsEntity.WHATSAPP_AUTO },
                schoolWhatsAppNumber = schoolWhatsAppNumber.trim(),
                reminderStartDay = safeStart,
                reminderEndDay = safeEnd
            )
        )
    }

    // --- Class & Section Workspace (for schools without existing Excel/Sheet data) ---

    suspend fun addClassSection(
        className: String,
        section: String,
        defaultMonthlyFee: Double,
        classTeacher: String
    ): Result<Unit> {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val instId = settings.activeInstitutionId.takeIf { it > 0L } ?: AppSettingsEntity.DEMO_INSTITUTION_ID
        val cleanClass = className.trim()
        val cleanSec = section.trim().uppercase().ifBlank { "A" }
        if (cleanClass.isBlank()) return Result.failure(IllegalArgumentException("Enter a class name"))
        if (defaultMonthlyFee <= 0.0) return Result.failure(IllegalArgumentException("Monthly fee must be greater than 0"))

        val inserted = dao.insertClassSection(
            ClassSectionEntity(
                institutionId = instId,
                className = cleanClass,
                section = cleanSec,
                defaultMonthlyFee = defaultMonthlyFee,
                classTeacher = classTeacher.trim()
            )
        )
        if (inserted == -1L) {
            return Result.failure(IllegalStateException("$cleanClass-$cleanSec already exists"))
        }
        return Result.success(Unit)
    }

    suspend fun updateClassSection(
        entity: ClassSectionEntity,
        applyFeeToExistingStudents: Boolean = false
    ) {
        dao.updateClassSection(entity)
        if (applyFeeToExistingStudents) {
            dao.updateMonthlyFeeForClassSection(
                institutionId = entity.institutionId,
                className = entity.className,
                section = entity.section,
                monthlyFee = entity.defaultMonthlyFee
            )
        }
    }

    suspend fun deleteClassSection(id: Long, alsoDeleteStudents: Boolean = false) {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val instId = settings.activeInstitutionId.takeIf { it > 0L } ?: AppSettingsEntity.DEMO_INSTITUTION_ID
        if (alsoDeleteStudents) {
            val target = dao.getClassSectionsByInstitutionOnce(instId).find { it.id == id }
            if (target != null) {
                dao.deleteStudentsByClassSection(instId, target.className, target.section)
            }
        }
        dao.deleteClassSection(id, instId)
    }

    suspend fun seedClassSectionPreset(presetKey: String): Int {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val instId = settings.activeInstitutionId.takeIf { it > 0L } ?: AppSettingsEntity.DEMO_INSTITUTION_ID
        val items = when (presetKey) {
            "PRE_PRIMARY" -> listOf(
                Triple("Nursery", "A", 1200.0),
                Triple("LKG", "A", 1400.0),
                Triple("UKG", "A", 1500.0)
            )
            "PRIMARY" -> (1..5).map { Triple("Class $it", "A", 1600.0 + (it - 1) * 150.0) }
            "MIDDLE" -> (6..8).map { Triple("Class $it", "A", 2200.0 + (it - 6) * 200.0) }
            "SENIOR" -> (9..12).map { Triple("Class $it", "A", 2800.0 + (it - 9) * 300.0) }
            else -> listOf(
                Triple("Nursery", "A", 1200.0),
                Triple("LKG", "A", 1400.0),
                Triple("UKG", "A", 1500.0)
            ) + (1..10).map { Triple("Class $it", "A", 1600.0 + (it - 1) * 160.0) }
        }
        var added = 0
        items.forEach { (cls, sec, fee) ->
            val res = dao.insertClassSection(
                ClassSectionEntity(
                    institutionId = instId,
                    className = cls,
                    section = sec,
                    defaultMonthlyFee = fee
                )
            )
            if (res > 0L) added++
        }
        return added
    }

    private suspend fun ensureClassSectionExists(instId: Long, className: String, section: String, monthlyFee: Double) {
        val cleanCls = className.trim()
        val cleanSec = section.trim().uppercase().ifBlank { "A" }
        if (cleanCls.isNotBlank()) {
            dao.insertClassSection(
                ClassSectionEntity(
                    institutionId = instId,
                    className = cleanCls,
                    section = cleanSec,
                    defaultMonthlyFee = monthlyFee.coerceAtLeast(100.0)
                )
            )
        }
    }

    data class BulkStudentInput(
        val name: String,
        val parentName: String,
        val mobile: String,
        val rollNumber: String,
        val monthlyFee: Double,
        val payerType: String = "REGULAR",
        val admissionNumber: String = ""
    )

    suspend fun bulkAddStudents(
        className: String,
        section: String,
        defaultFee: Double,
        rows: List<BulkStudentInput>,
        monthKey: String
    ): Int {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val instId = settings.activeInstitutionId.takeIf { it > 0L } ?: AppSettingsEntity.DEMO_INSTITUTION_ID
        val cleanClass = className.trim()
        val cleanSec = section.trim().uppercase().ifBlank { "A" }
        ensureClassSectionExists(instId, cleanClass, cleanSec, defaultFee)
        var added = 0
        rows.forEach { row ->
            val nm = row.name.trim()
            if (nm.isBlank()) return@forEach
            val fee = if (row.monthlyFee > 0.0) row.monthlyFee else defaultFee.coerceAtLeast(100.0)
            val id = dao.insertStudent(
                StudentEntity(
                    institutionId = instId,
                    name = nm,
                    parentName = row.parentName.trim().ifBlank { "Parent of $nm" },
                    mobileNumber = row.mobile.filter { it.isDigit() }.takeLast(10),
                    countryCode = settings.defaultCountryCode,
                    className = cleanClass,
                    section = cleanSec,
                    rollNumber = row.rollNumber.trim().ifBlank { "${added + 1}" },
                    admissionNumber = row.admissionNumber.trim().uppercase(),
                    payerType = row.payerType,
                    redListSelected = true,
                    monthlyFee = fee
                )
            )
            dao.insertFeeRecord(
                FeeRecordEntity(
                    institutionId = instId,
                    studentId = id,
                    monthKey = monthKey,
                    title = "Monthly Tuition Fee",
                    amount = fee,
                    category = "TUITION",
                    dueDate = "$monthKey-10"
                )
            )
            added++
        }
        return added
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
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val instId = settings.activeInstitutionId.takeIf { it > 0L } ?: AppSettingsEntity.DEMO_INSTITUTION_ID
        val cleanReceipt = receiptNo.trim().ifBlank {
            "RCP-${System.currentTimeMillis() % 100000}"
        }
        return dao.insertPayment(
            PaymentLogEntity(
                institutionId = instId,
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
        monthKey: String,
        admissionNumber: String = ""
    ): Long {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val instId = settings.activeInstitutionId.takeIf { it > 0L } ?: AppSettingsEntity.DEMO_INSTITUTION_ID
        val cleanClass = className.trim()
        val cleanSec = section.trim().uppercase().ifBlank { "A" }
        ensureClassSectionExists(instId, cleanClass, cleanSec, monthlyFee)
        val id = dao.insertStudent(
            StudentEntity(
                institutionId = instId,
                name = name.trim(),
                parentName = parentName.trim(),
                mobileNumber = mobile.filter { it.isDigit() },
                countryCode = settings.defaultCountryCode,
                className = cleanClass,
                section = cleanSec,
                rollNumber = rollNumber.trim(),
                admissionNumber = admissionNumber.trim().uppercase(),
                payerType = payerType,
                redListSelected = true,
                monthlyFee = monthlyFee
            )
        )
        dao.insertFeeRecord(
            FeeRecordEntity(
                institutionId = instId,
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

    suspend fun updateStudent(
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
        val cleanClass = className.trim().ifBlank { existing.className }
        val cleanSec = section.trim().uppercase().ifBlank { existing.section }
        ensureClassSectionExists(existing.institutionId, cleanClass, cleanSec, monthlyFee)
        dao.updateStudent(
            existing.copy(
                name = name.trim().ifBlank { existing.name },
                parentName = parentName.trim().ifBlank { existing.parentName },
                mobileNumber = mobile.filter { it.isDigit() },
                className = cleanClass,
                section = cleanSec,
                rollNumber = rollNumber.trim().ifBlank { existing.rollNumber },
                admissionNumber = admissionNumber.trim().uppercase(),
                payerType = payerType,
                monthlyFee = monthlyFee
            )
        )
    }

    suspend fun deleteStudent(studentId: Long) {
        dao.deleteStudent(studentId)
    }

    suspend fun updateFeeRecord(
        existing: FeeRecordEntity,
        title: String,
        amount: Double,
        category: String,
        dueDate: String
    ) {
        dao.updateFeeRecord(
            existing.copy(
                title = title.trim().ifBlank { existing.title },
                amount = amount.coerceAtLeast(0.0),
                category = category.ifBlank { existing.category },
                dueDate = dueDate.trim().ifBlank { existing.dueDate }
            )
        )
    }

    suspend fun deleteFeeRecord(feeId: Long) {
        dao.deleteFeeRecord(feeId)
    }

    suspend fun addFeeOrFine(
        targetStudentIds: List<Long>,
        monthKey: String,
        title: String,
        amount: Double,
        category: String,
        dueDate: String
    ) {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val instId = settings.activeInstitutionId.takeIf { it > 0L } ?: AppSettingsEntity.DEMO_INSTITUTION_ID
        val records = targetStudentIds.map { sid ->
            FeeRecordEntity(
                institutionId = instId,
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
        val instId = settings.activeInstitutionId.takeIf { it > 0L } ?: AppSettingsEntity.DEMO_INSTITUTION_ID
        val existing = dao.getStudentsByInstitutionOnce(instId)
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
                        monthlyFee = row.monthlyFee,
                        admissionNumber = row.admissionNumber.ifBlank { matched.admissionNumber }
                    )
                )
                matched.id
            } else {
                val created = StudentEntity(
                    institutionId = instId,
                    name = row.name,
                    parentName = row.parentName,
                    mobileNumber = row.mobileNumber,
                    countryCode = settings.defaultCountryCode,
                    className = row.className,
                    section = row.section,
                    rollNumber = row.rollNumber,
                    admissionNumber = row.admissionNumber.trim().uppercase(),
                    payerType = row.payerType,
                    redListSelected = true,
                    monthlyFee = row.monthlyFee
                )
                val newId = dao.insertStudent(created)
                byKey[key] = created.copy(id = newId)
                ensureClassSectionExists(instId, row.className, row.section, row.monthlyFee)
                dao.insertFeeRecord(
                    FeeRecordEntity(
                        institutionId = instId,
                        studentId = newId,
                        monthKey = monthKey,
                        title = "Monthly Tuition Fee",
                        amount = row.monthlyFee,
                        category = "TUITION",
                        dueDate = "$monthKey-10"
                    )
                )
                // If sheet lists a higher pending/due balance than the current month's fee, carry it over
                val extraPriorDue = row.extraDue + row.paidAmount - row.monthlyFee
                if (extraPriorDue > 50.0) {
                    dao.insertFeeRecord(
                        FeeRecordEntity(
                            institutionId = instId,
                            studentId = newId,
                            monthKey = monthKey,
                            title = "Previous Balance (Imported)",
                            amount = extraPriorDue,
                            category = "OTHER",
                            dueDate = "$monthKey-01"
                        )
                    )
                }
                newId
            }

            if (row.paidAmount > 0.0 && matched == null) {
                dao.insertPayment(
                    PaymentLogEntity(
                        institutionId = instId,
                        studentId = studentId,
                        monthKey = monthKey,
                        amount = row.paidAmount,
                        mode = "CASH",
                        receiptNo = "IMP-${importedCount + 101}",
                        referenceNote = "Imported from Excel / Google Sheet"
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
        val institutions = dao.getAllInstitutionsOnce()
        val staff = dao.getAllStaffOnce()
        val classSections = dao.getAllClassSectionsOnce()
        val students = dao.getAllStudentsOnce()
        val fees = dao.getAllFeeRecordsOnce()
        val payments = dao.getAllPaymentsOnce()
        val latestUpdate = dao.getLatestAdminUpdateOnce()
        val result = gasSyncService.pushToGas(
            settings.gasWebAppUrl, settings, institutions, staff, students, fees, payments, latestUpdate, classSections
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
            if (payload.institutions.isNotEmpty()) {
                payload.institutions.forEach { dao.upsertInstitution(it) }
            }
            if (payload.staffAccounts.isNotEmpty()) {
                dao.upsertStaffBatch(payload.staffAccounts)
            }
            if (payload.classSections.isNotEmpty()) {
                dao.insertClassSections(payload.classSections)
            }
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
            "Pulled ${payload.students.size} students, ${payload.staffAccounts.size} staff & ${payload.payments.size} payments"
        }
    }
}
