package com.example.data

import android.net.Uri
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

enum class BucketCategory {
    ALL,
    RECEIVED,
    DELAYED_REGULAR,
    CRITICAL_OVERDUE
}

data class StudentLedgerSummary(
    val student: StudentEntity,
    val selectedMonthExpected: Double,
    val selectedMonthPaid: Double,
    val selectedMonthDue: Double,
    val cumulativeExpected: Double,
    val cumulativePaid: Double,
    val totalDue: Double,
    val monthsPending: Int,
    val isPaidThisMonth: Boolean,
    val isDelayedRegular: Boolean,
    val isCriticalOverdue: Boolean,
    val monthFees: List<FeeRecordEntity>,
    val monthPayments: List<PaymentLogEntity>,
    val allPayments: List<PaymentLogEntity>,
    val allFees: List<FeeRecordEntity>
) {
    fun matchesSearch(rawQuery: String): Boolean {
        val q = rawQuery.trim().lowercase()
        if (q.isEmpty()) return true
        val digitsQuery = q.filter { it.isDigit() }
        return student.name.lowercase().contains(q) ||
            student.admissionNumber.lowercase().contains(q) ||
            student.parentName.lowercase().contains(q) ||
            student.rollNumber.lowercase().contains(q) ||
            student.className.lowercase().contains(q) ||
            student.section.lowercase().contains(q) ||
            "${student.className}-${student.section}".lowercase().contains(q) ||
            student.mobileNumber.contains(q) ||
            (digitsQuery.length >= 3 && student.mobileNumber.filter { it.isDigit() }.contains(digitsQuery))
    }
}

data class ClassBreakdown(
    val className: String,
    val studentCount: Int,
    val expectedAmount: Double,
    val receivedAmount: Double,
    val dueAmount: Double,
    val delayedCount: Int,
    val criticalCount: Int,
    val students: List<StudentLedgerSummary>
) {
    val collectionRatio: Float
        get() = if (expectedAmount <= 0.0) 0f else (receivedAmount / expectedAmount).toFloat().coerceIn(0f, 1f)
}

data class PaymentWithStudent(
    val payment: PaymentLogEntity,
    val student: StudentEntity
)

data class MonthlyDashboardStats(
    val monthKey: String,
    val totalExpected: Double,
    val totalReceived: Double,
    val totalDueAll: Double,
    val paidStudentCount: Int,
    val delayedRegularList: List<StudentLedgerSummary>,
    val delayedRegularAmount: Double,
    val criticalOverdueList: List<StudentLedgerSummary>,
    val criticalOverdueAmount: Double,
    val yellowDueList: List<StudentLedgerSummary> = emptyList(),
    val paidStudentList: List<StudentLedgerSummary>,
    val classBreakdowns: List<ClassBreakdown>,
    val monthPayments: List<PaymentWithStudent>,
    val allSummaries: List<StudentLedgerSummary>,
    val classes: List<String>
) {
    val collectionPercentage: Int
        get() = if (totalExpected <= 0.0) 0 else ((totalReceived / totalExpected) * 100).toInt().coerceIn(0, 100)

    val allPendingDueList: List<StudentLedgerSummary>
        get() = criticalOverdueList + yellowDueList

    val yellowDueAmount: Double
        get() = yellowDueList.sumOf { it.totalDue }
}

data class ReminderWindowStatus(
    val todayDay: Int,
    val startDay: Int,
    val endDay: Int,
    val isActive: Boolean,
    val daysRemaining: Int,
    val daysUntilNext: Int
)

object FeeReminderWindow {
    fun evaluate(startDay: Int = 5, endDay: Int = 10, nowMillis: Long = System.currentTimeMillis()): ReminderWindowStatus {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val safeStart = startDay.coerceIn(1, 28)
        val safeEnd = endDay.coerceIn(safeStart, 31)
        val isActive = day in safeStart..safeEnd
        val daysRemaining = if (isActive) (safeEnd - day) else 0
        val daysUntilNext = if (day < safeStart) {
            safeStart - day
        } else if (day > safeEnd) {
            val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            (maxDay - day) + safeStart
        } else {
            0
        }
        return ReminderWindowStatus(
            todayDay = day,
            startDay = safeStart,
            endDay = safeEnd,
            isActive = isActive,
            daysRemaining = daysRemaining,
            daysUntilNext = daysUntilNext
        )
    }

    fun ordinal(day: Int): String {
        val mod100 = day % 100
        if (mod100 in 11..13) return "${day}th"
        return when (day % 10) {
            1 -> "${day}st"
            2 -> "${day}nd"
            3 -> "${day}rd"
            else -> "${day}th"
        }
    }
}

object LedgerCalculator {

    fun compute(
        monthKey: String,
        students: List<StudentEntity>,
        fees: List<FeeRecordEntity>,
        payments: List<PaymentLogEntity>
    ): MonthlyDashboardStats {
        val feesByStudent = fees.groupBy { it.studentId }
        val paymentsByStudent = payments.groupBy { it.studentId }
        val studentMap = students.associateBy { it.id }

        val summaries = students.map { student ->
            val stFees = feesByStudent[student.id].orEmpty()
            val stPayments = paymentsByStudent[student.id].orEmpty()

            val monthFees = stFees.filter { it.monthKey == monthKey }
            val monthPayments = stPayments.filter { it.monthKey == monthKey }

            val monthExpected = monthFees.sumOf { it.amount }
            val monthPaid = monthPayments.sumOf { it.amount }
            val monthDue = max(0.0, monthExpected - monthPaid)

            // Cumulative up to and including selected monthKey (lexicographical YYYY-MM comparison)
            val cumulativeFees = stFees.filter { it.monthKey <= monthKey }
            val cumulativePayments = stPayments.filter { it.monthKey <= monthKey }
            val cumulativeExpected = cumulativeFees.sumOf { it.amount }
            val cumulativePaid = cumulativePayments.sumOf { it.amount }
            val totalDue = max(0.0, cumulativeExpected - cumulativePaid)

            // Calculate how many distinct months are unpaid (FIFO allocation of cumulative payments)
            val monthsPending = computeMonthsPending(cumulativeFees, cumulativePaid, student.monthlyFee)

            val isCritical = totalDue > 0.01 && monthsPending >= 2
            val isDelayedRegular = !isCritical &&
                totalDue > 0.01 &&
                student.payerType.equals("REGULAR", ignoreCase = true)
            val isPaidThisMonth = monthPaid > 0.01

            StudentLedgerSummary(
                student = student,
                selectedMonthExpected = monthExpected,
                selectedMonthPaid = monthPaid,
                selectedMonthDue = monthDue,
                cumulativeExpected = cumulativeExpected,
                cumulativePaid = cumulativePaid,
                totalDue = totalDue,
                monthsPending = monthsPending,
                isPaidThisMonth = isPaidThisMonth,
                isDelayedRegular = isDelayedRegular,
                isCriticalOverdue = isCritical,
                monthFees = monthFees,
                monthPayments = monthPayments.sortedByDescending { it.paidDate },
                allPayments = stPayments.sortedByDescending { it.paidDate },
                allFees = stFees.sortedByDescending { it.monthKey }
            )
        }

        val totalExpected = summaries.sumOf { it.selectedMonthExpected }
        val totalReceived = summaries.sumOf { it.selectedMonthPaid }
        val totalDueAll = summaries.sumOf { it.totalDue }

        val paidList = summaries.filter { it.isPaidThisMonth }
            .sortedByDescending { it.selectedMonthPaid }
        val delayedList = summaries.filter { it.isDelayedRegular }
            .sortedByDescending { it.totalDue }
        val criticalList = summaries.filter { it.isCriticalOverdue }
            .sortedWith(compareByDescending<StudentLedgerSummary> { it.monthsPending }.thenByDescending { it.totalDue })
        val yellowDueList = summaries.filter { !it.isCriticalOverdue && it.totalDue > 0.01 }
            .sortedWith(compareBy<StudentLedgerSummary> { classSortOrder(it.student.className) }.thenByDescending { it.totalDue })

        val classBreakdowns = summaries
            .groupBy { it.student.className }
            .entries
            .sortedBy { classSortOrder(it.key) }
            .map { (cls, list) ->
                ClassBreakdown(
                    className = cls,
                    studentCount = list.size,
                    expectedAmount = list.sumOf { it.selectedMonthExpected },
                    receivedAmount = list.sumOf { it.selectedMonthPaid },
                    dueAmount = list.sumOf { it.totalDue },
                    delayedCount = list.count { it.isDelayedRegular },
                    criticalCount = list.count { it.isCriticalOverdue },
                    students = list.sortedWith(
                        compareBy<StudentLedgerSummary> { it.student.section }
                            .thenBy { it.student.rollNumber.toIntOrNull() ?: 999 }
                    )
                )
            }

        val monthPaymentsWithStudent = payments
            .filter { it.monthKey == monthKey }
            .mapNotNull { payment ->
                studentMap[payment.studentId]?.let { PaymentWithStudent(payment, it) }
            }
            .sortedByDescending { it.payment.paidDate }

        return MonthlyDashboardStats(
            monthKey = monthKey,
            totalExpected = totalExpected,
            totalReceived = totalReceived,
            totalDueAll = totalDueAll,
            paidStudentCount = paidList.size,
            delayedRegularList = delayedList,
            delayedRegularAmount = delayedList.sumOf { it.totalDue },
            criticalOverdueList = criticalList,
            criticalOverdueAmount = criticalList.sumOf { it.totalDue },
            yellowDueList = yellowDueList,
            paidStudentList = paidList,
            classBreakdowns = classBreakdowns,
            monthPayments = monthPaymentsWithStudent,
            allSummaries = summaries,
            classes = classBreakdowns.map { it.className }
        )
    }

    private fun computeMonthsPending(
        cumulativeFees: List<FeeRecordEntity>,
        cumulativePaid: Double,
        fallbackMonthlyFee: Double
    ): Int {
        if (cumulativeFees.isEmpty()) return 0
        val feesByMonth = cumulativeFees
            .groupBy { it.monthKey }
            .toSortedMap()

        var remainingCredit = cumulativePaid
        var unpaidMonthsCount = 0

        for ((_, records) in feesByMonth) {
            val monthCharge = records.sumOf { it.amount }
            if (remainingCredit >= monthCharge - 0.5) {
                remainingCredit -= monthCharge
            } else {
                unpaidMonthsCount++
                remainingCredit = 0.0
            }
        }

        if (unpaidMonthsCount == 0) {
            val totalCharge = cumulativeFees.sumOf { it.amount }
            val diff = totalCharge - cumulativePaid
            if (diff > 1.0 && fallbackMonthlyFee > 0) {
                return max(1, ceil(diff / fallbackMonthlyFee).toInt())
            }
        }
        return unpaidMonthsCount
    }

    private fun classSortOrder(className: String): Int {
        val num = Regex("""\d+""").find(className)?.value?.toIntOrNull()
        return num ?: 99
    }
}

object Formatters {
    private val indianLocale = Locale.Builder().setLanguage("en").setRegion("IN").build()
    private val rupeeFormatter: NumberFormat = NumberFormat.getCurrencyInstance(indianLocale).apply {
        maximumFractionDigits = 0
    }
    private val dateFormatter = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
    private val dateTimeFormatter = SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH)
    private val monthInputFormatter = SimpleDateFormat("yyyy-MM", Locale.ENGLISH)
    private val monthDisplayFormatter = SimpleDateFormat("MMM yyyy", Locale.ENGLISH)

    fun inr(amount: Double): String = rupeeFormatter.format(amount)

    fun formatDate(millis: Long): String = if (millis <= 0L) "Never" else dateFormatter.format(Date(millis))

    fun formatDateTime(millis: Long): String = if (millis <= 0L) "Not synced yet" else dateTimeFormatter.format(Date(millis))

    fun monthLabel(monthKey: String): String {
        return try {
            val date = monthInputFormatter.parse(monthKey)
            if (date != null) monthDisplayFormatter.format(date) else monthKey
        } catch (_: Exception) {
            monthKey
        }
    }

    fun buildWhatsAppMessage(
        summary: StudentLedgerSummary,
        schoolName: String,
        selectedMonth: String,
        schoolWhatsAppNumber: String = "",
        reminderStartDay: Int = 5,
        reminderEndDay: Int = 10
    ): String {
        val st = summary.student
        val dueFormatted = inr(summary.totalDue)
        val pendingText = if (summary.monthsPending >= 2) {
            "${summary.monthsPending} months overdue (Urgent)"
        } else {
            "Pending for ${monthLabel(selectedMonth)}"
        }
        val windowStr = "${FeeReminderWindow.ordinal(reminderStartDay)}–${FeeReminderWindow.ordinal(reminderEndDay)}"
        return buildString {
            append("Namaste ${st.parentName} ji,\n")
            append("Fee Reminder from *$schoolName*\n\n")
            append("Student Name: *${st.name}*\n")
            if (st.admissionNumber.isNotBlank()) {
                append("Admission No.: *${st.admissionNumber}*\n")
            }
            append("Class: *${st.className}*\n")
            append("Section: *${st.section}*\n")
            append("Roll No.: *${st.rollNumber}*\n")
            append("Status: $pendingText\n")
            append("Due Amount: *$dueFormatted*\n\n")
            append("Kindly deposit the pending fee during the monthly payment window ($windowStr) via Cash, UPI, Bank Transfer, or Cheque at the school office.\n")
            append("Please ignore if already paid.\n")
            if (schoolWhatsAppNumber.isNotBlank()) {
                append("\nRegards,\n*$schoolName*\nOfficial WhatsApp: $schoolWhatsAppNumber")
            } else {
                append("\nRegards,\n*$schoolName*")
            }
        }
    }

    fun buildWhatsAppUrl(
        countryCode: String,
        mobileNumber: String,
        message: String
    ): String {
        val cleanCode = countryCode.filter { it.isDigit() }.ifEmpty { "91" }
        var cleanMobile = mobileNumber.filter { it.isDigit() }
        if (cleanMobile.length == 12 && cleanMobile.startsWith(cleanCode)) {
            cleanMobile = cleanMobile.removePrefix(cleanCode)
        } else if (cleanMobile.length == 11 && cleanMobile.startsWith("0")) {
            cleanMobile = cleanMobile.removePrefix("0")
        }
        val fullNumber = "$cleanCode$cleanMobile"
        val encoded = Uri.encode(message)
        return "https://wa.me/$fullNumber?text=$encoded"
    }
}

object PinHasher {
    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$pin".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    fun verify(pin: String, salt: String, expectedHash: String): Boolean {
        if (expectedHash.isBlank() || salt.isBlank()) return false
        return MessageDigest.isEqual(
            hashPin(pin, salt).toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }
}
