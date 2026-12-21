package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val parentName: String,
    val mobileNumber: String,
    val countryCode: String = "91",
    val className: String,
    val section: String,
    val rollNumber: String,
    val payerType: String = "REGULAR", // "REGULAR" or "IRREGULAR"
    val redListSelected: Boolean = true, // Persistent checkbox for Red-list alerts & queue
    val monthlyFee: Double,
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
    indices = [Index("studentId"), Index("monthKey")]
)
data class FeeRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
    indices = [Index("studentId"), Index("monthKey")]
)
data class PaymentLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
    val schoolName: String = "Saraswati Vidya Mandir Public School",
    val defaultCountryCode: String = "91",
    val gasWebAppUrl: String = "",
    val selectedMonth: String = "2026-12",
    val lastSyncAt: Long = 0L,
    val adminPinHash: String = "",
    val adminPinSalt: String = "",
    val appVersion: String = "1.0.0",
    val sampleInitialized: Boolean = false
)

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
