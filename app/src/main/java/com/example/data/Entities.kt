package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "institutions",
    indices = [Index(value = ["institutionCode"], unique = true), Index(value = ["email"], unique = true)]
)
data class InstitutionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val institutionName: String,
    val institutionCode: String, // Unique uppercase code e.g. "MSCS01"
    val email: String,
    val mobile: String,
    val adminUserId: String,
    val adminPasswordHash: String,
    val adminPasswordSalt: String,
    val recoveryQuestion: String,
    val recoveryAnswerHash: String,
    val recoveryAnswerSalt: String,
    val logoPath: String = "",
    val authProvider: String = "LOCAL", // "LOCAL" or "GOOGLE"
    val googleSpreadsheetId: String = "",
    val googleSheetUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "staff_accounts",
    foreignKeys = [
        ForeignKey(
            entity = InstitutionEntity::class,
            parentColumns = ["id"],
            childColumns = ["institutionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("institutionId"), Index(value = ["institutionId", "userId"], unique = true)]
)
data class StaffAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val institutionId: Long,
    val fullName: String,
    val role: String, // "PRINCIPAL" or "CASHIER"
    val userId: String, // Lowercase trimmed unique per institution
    val passwordHash: String,
    val passwordSalt: String,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "students",
    indices = [Index("institutionId")]
)
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val institutionId: Long = 1L,
    val name: String,
    val parentName: String,
    val mobileNumber: String,
    val countryCode: String = "91",
    val className: String,
    val section: String,
    val rollNumber: String,
    val admissionNumber: String = "",
    val payerType: String = "REGULAR", // "REGULAR" or "IRREGULAR"
    val redListSelected: Boolean = true, // Persistent checkbox for Red-list alerts & queue
    val monthlyFee: Double,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "class_sections",
    indices = [
        Index("institutionId"),
        Index(value = ["institutionId", "className", "section"], unique = true)
    ]
)
data class ClassSectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val institutionId: Long = 1L,
    val className: String, // e.g. "Class 5", "Nursery"
    val section: String = "A", // e.g. "A", "B"
    val defaultMonthlyFee: Double = 2000.0,
    val classTeacher: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "fee_records",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("studentId"), Index("monthKey"), Index("institutionId")]
)
data class FeeRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val institutionId: Long = 1L,
    val studentId: Long,
    val monthKey: String, // YYYY-MM format, e.g. "2026-12"
    val title: String,
    val amount: Double,
    val category: String = "TUITION", // "TUITION", "TRANSPORT", "EXAM", "FINE", "OTHER"
    val dueDate: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "payment_logs",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("studentId"), Index("monthKey"), Index("institutionId")]
)
data class PaymentLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val institutionId: Long = 1L,
    val studentId: Long,
    val monthKey: String, // Month applied to, e.g. "2026-12"
    val amount: Double,
    val mode: String, // "CASH", "UPI", "BANK", "CHEQUE"
    val receiptNo: String,
    val referenceNote: String = "",
    val paidDate: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val schoolName: String = "Maa Savitri Consultancy Services",
    val defaultCountryCode: String = "91",
    val gasWebAppUrl: String = DEFAULT_GAS_WEB_APP_URL,
    val selectedMonth: String = "2026-12",
    val lastSyncAt: Long = 0L,
    val adminPinHash: String = "",
    val adminPinSalt: String = "",
    val appVersion: String = "1.0.0",
    val sampleInitialized: Boolean = false,
    // Active authenticated session
    val activeInstitutionId: Long = 0L, // 0 = signed out
    val activeUserRole: String = "", // "ADMIN", "PRINCIPAL", "CASHIER", "DEMO"
    val activeUserId: String = "",
    val activeUserName: String = "",
    val activeLogoPath: String = "",
    // Easy Excel / Google Sheets connection & one-login sync
    val googleSheetUrl: String = "",
    val autoSyncOnLogin: Boolean = false,
    // Private per-school Google Drive Sheet linked via Gmail Sign-In
    val activeGoogleSpreadsheetId: String = "",
    val activeGoogleEmail: String = "",
    // School WhatsApp & monthly fee reminder window (default: 5th to 10th)
    val preferredWhatsAppApp: String = WHATSAPP_AUTO, // "AUTO", "BUSINESS", "PERSONAL"
    val schoolWhatsAppNumber: String = "",
    val reminderStartDay: Int = 5,
    val reminderEndDay: Int = 10
) {
    companion object {
        const val WHATSAPP_AUTO = "AUTO"
        const val WHATSAPP_BUSINESS = "BUSINESS"
        const val WHATSAPP_PERSONAL = "PERSONAL"
        // Cleared for commercial isolation: each school uses its own private Google Sheet via Gmail Sign-In
        // (or optionally configures its own Apps Script Web App URL in Settings).
        const val DEFAULT_GAS_WEB_APP_URL = ""
        const val DEMO_INSTITUTION_ID = 1L
        const val ROLE_ADMIN = "ADMIN"
        const val ROLE_PRINCIPAL = "PRINCIPAL"
        const val ROLE_CASHIER = "CASHIER"
        const val ROLE_DEMO = "DEMO"
    }
}

@Entity(tableName = "admin_updates")
data class AdminUpdateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val version: String,
    val title: String,
    val releaseNotes: String,
    val forceUpdate: Boolean = false,
    val bannerMessage: String = "",
    val isActive: Boolean = true,
    val isDismissed: Boolean = false,
    val publishedAt: Long = System.currentTimeMillis()
)
