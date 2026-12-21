package com.example.data

import java.util.Calendar

object SampleDataProvider {

    val availableMonths = listOf(
        "2026-09",
        "2026-10",
        "2026-11",
        "2026-12",
        "2027-01"
    )

    private data class SeedStudent(
        val name: String,
        val parentName: String,
        val mobile: String,
        val className: String,
        val section: String,
        val roll: String,
        val payerType: String,
        val monthlyFee: Double,
        val unpaidMonths: List<String>, // Which months remain unpaid
        val partialDecPaid: Double = 0.0,
        val transportFee: Double = 0.0,
        val fineAmount: Double = 0.0,
        val redListSelected: Boolean = true,
        val paymentMode: String = "UPI"
    )

    private val seedStudents = listOf(
        // Fully paid (Green)
        SeedStudent("Aarav Sharma", "Rajesh Sharma", "9810123401", "Class 10", "A", "01", "REGULAR", 3200.0, emptyList(), transportFee = 800.0, paymentMode = "UPI"),
        SeedStudent("Ananya Verma", "Suresh Verma", "9810123402", "Class 10", "A", "02", "REGULAR", 3200.0, emptyList(), paymentMode = "BANK"),
        SeedStudent("Ishaan Patel", "Mahesh Patel", "9810123403", "Class 9", "A", "05", "REGULAR", 2900.0, emptyList(), transportFee = 750.0, paymentMode = "CASH"),
        SeedStudent("Diya Nair", "Prakash Nair", "9810123404", "Class 9", "B", "11", "REGULAR", 2900.0, emptyList(), paymentMode = "UPI"),
        SeedStudent("Vihaan Kulkarni", "Nitin Kulkarni", "9810123405", "Class 8", "A", "03", "REGULAR", 2600.0, emptyList(), paymentMode = "CHEQUE"),
        SeedStudent("Meera Iyer", "Venkat Iyer", "9810123406", "Class 8", "B", "08", "REGULAR", 2600.0, emptyList(), transportFee = 650.0, paymentMode = "UPI"),
        SeedStudent("Kabir Joshi", "Deepak Joshi", "9810123407", "Class 6", "A", "02", "REGULAR", 2200.0, emptyList(), paymentMode = "CASH"),
        SeedStudent("Saanvi Reddy", "Ramesh Reddy", "9810123408", "Class 5", "A", "04", "REGULAR", 2000.0, emptyList(), transportFee = 600.0, paymentMode = "UPI"),
        SeedStudent("Riya Deshmukh", "Sanjay Deshmukh", "9810123409", "Class 4", "A", "07", "REGULAR", 1900.0, emptyList(), paymentMode = "BANK"),
        SeedStudent("Reyansh Bose", "Subhash Bose", "9810123410", "Class 2", "A", "01", "REGULAR", 1700.0, emptyList(), paymentMode = "UPI"),

        // Delayed Regular Payers (Yellow — only Dec 2026 delayed / < 2 months)
        SeedStudent("Priya Kumari", "Manoj Kumar", "9876543211", "Class 10", "A", "09", "REGULAR", 3200.0, listOf("2026-12"), paymentMode = "UPI"),
        SeedStudent("Aditya Mishra", "Ashok Mishra", "9876543212", "Class 9", "A", "14", "REGULAR", 2900.0, listOf("2026-12"), transportFee = 750.0, paymentMode = "CASH"),
        SeedStudent("Kavya Singh", "Birendra Singh", "9876543213", "Class 8", "A", "12", "REGULAR", 2600.0, listOf("2026-12"), partialDecPaid = 1000.0, paymentMode = "UPI"),
        SeedStudent("Arjun Chauhan", "Vikram Chauhan", "9876543214", "Class 6", "B", "06", "REGULAR", 2200.0, listOf("2026-12"), paymentMode = "BANK"),
        SeedStudent("Nisha Gupta", "Anil Gupta", "9876543215", "Class 5", "B", "09", "REGULAR", 2000.0, listOf("2026-12"), paymentMode = "CASH"),
        SeedStudent("Tanvi Tiwari", "Rakesh Tiwari", "9876543216", "Class 3", "A", "03", "REGULAR", 1800.0, listOf("2026-12"), paymentMode = "UPI"),

        // Critical Overdue 2+ Months (Red)
        SeedStudent("Rohan Yadav", "Sunil Yadav", "9911223301", "Class 10", "B", "17", "IRREGULAR", 3200.0, listOf("2026-10", "2026-11", "2026-12"), transportFee = 800.0, fineAmount = 300.0, redListSelected = true),
        SeedStudent("Sneha Thakur", "Pankaj Thakur", "9911223302", "Class 9", "B", "19", "IRREGULAR", 2900.0, listOf("2026-11", "2026-12"), fineAmount = 200.0, redListSelected = true),
        SeedStudent("Aryan Dubey", "Harish Dubey", "9911223303", "Class 8", "B", "21", "IRREGULAR", 2600.0, listOf("2026-09", "2026-10", "2026-11", "2026-12"), transportFee = 650.0, fineAmount = 500.0, redListSelected = true),
        SeedStudent("Pooja Sinha", "Vinod Sinha", "9911223304", "Class 7", "A", "04", "IRREGULAR", 2400.0, listOf("2026-11", "2026-12"), redListSelected = true),
        SeedStudent("Devansh Pandey", "Santosh Pandey", "9911223305", "Class 7", "B", "15", "REGULAR", 2400.0, listOf("2026-10", "2026-11", "2026-12"), fineAmount = 250.0, redListSelected = false), // Excluded checkbox demo
        SeedStudent("Zoya Khan", "Imran Khan", "9911223306", "Class 6", "A", "18", "IRREGULAR", 2200.0, listOf("2026-11", "2026-12"), transportFee = 600.0, redListSelected = true),
        SeedStudent("Karan Malhotra", "Rajiv Malhotra", "9911223307", "Class 4", "B", "11", "IRREGULAR", 1900.0, listOf("2026-10", "2026-11", "2026-12"), fineAmount = 150.0, redListSelected = true),
        SeedStudent("Manya Aggarwal", "Gaurav Aggarwal", "9911223308", "Class 2", "B", "08", "IRREGULAR", 1700.0, listOf("2026-11", "2026-12"), redListSelected = false) // Excluded checkbox demo
    )

    suspend fun populateDatabase(dao: FeeLedgerDao, institutionId: Long = AppSettingsEntity.DEMO_INSTITUTION_ID) {
        if (dao.getInstitutionById(institutionId) == null) {
            dao.upsertInstitution(
                InstitutionEntity(
                    id = institutionId,
                    institutionName = "Maa Savitri Consultancy Services",
                    institutionCode = "MSCS01",
                    email = "demo@mscs.local",
                    mobile = "9810000000",
                    adminUserId = "demo_admin",
                    adminPasswordHash = "", // Demo workspace only — no hardcoded login password
                    adminPasswordSalt = "",
                    recoveryQuestion = "Sign up a new institution to enable Admin password login & recovery",
                    recoveryAnswerHash = "",
                    recoveryAnswerSalt = ""
                )
            )
        }

        val baseMonths = listOf("2026-09", "2026-10", "2026-11", "2026-12")
        val now = System.currentTimeMillis()

        val studentEntities = seedStudents.map { seed ->
            StudentEntity(
                institutionId = institutionId,
                name = seed.name,
                parentName = seed.parentName,
                mobileNumber = seed.mobile,
                countryCode = "91",
                className = seed.className,
                section = seed.section,
                rollNumber = seed.roll,
                payerType = seed.payerType,
                redListSelected = seed.redListSelected,
                monthlyFee = seed.monthlyFee,
                createdAt = now
            )
        }

        val insertedIds = dao.insertStudents(studentEntities)
        val feeRecords = mutableListOf<FeeRecordEntity>()
        val paymentLogs = mutableListOf<PaymentLogEntity>()
        var receiptSeq = 1001

        seedStudents.forEachIndexed { index, seed ->
            val studentId = insertedIds[index]
            baseMonths.forEachIndexed { mIdx, monthKey ->
                val dueDay = "10"
                feeRecords += FeeRecordEntity(
                    institutionId = institutionId,
                    studentId = studentId,
                    monthKey = monthKey,
                    title = "Monthly Tuition Fee",
                    amount = seed.monthlyFee,
                    category = "TUITION",
                    dueDate = "$monthKey-$dueDay",
                    createdAt = now - (4 - mIdx) * 2_592_000_000L
                )

                var monthTotal = seed.monthlyFee
                if (seed.transportFee > 0) {
                    feeRecords += FeeRecordEntity(
                        institutionId = institutionId,
                        studentId = studentId,
                        monthKey = monthKey,
                        title = "School Bus Transport",
                        amount = seed.transportFee,
                        category = "TRANSPORT",
                        dueDate = "$monthKey-$dueDay",
                        createdAt = now - (4 - mIdx) * 2_592_000_000L
                    )
                    monthTotal += seed.transportFee
                }

                // Add a late fine in Dec 2026 for heavily overdue students
                if (monthKey == "2026-12" && seed.fineAmount > 0) {
                    feeRecords += FeeRecordEntity(
                        institutionId = institutionId,
                        studentId = studentId,
                        monthKey = monthKey,
                        title = "Late Fee Fine",
                        amount = seed.fineAmount,
                        category = "FINE",
                        dueDate = "$monthKey-20",
                        createdAt = now
                    )
                    monthTotal += seed.fineAmount
                }

                // Add exam fee in Dec 2026 for senior classes
                if (monthKey == "2026-12" && (seed.className == "Class 10" || seed.className == "Class 9")) {
                    feeRecords += FeeRecordEntity(
                        institutionId = institutionId,
                        studentId = studentId,
                        monthKey = monthKey,
                        title = "Half-Yearly Exam Fee",
                        amount = 450.0,
                        category = "EXAM",
                        dueDate = "$monthKey-15",
                        createdAt = now - 400_000_000L
                    )
                    monthTotal += 450.0
                }

                val cal = Calendar.getInstance().apply {
                    val parts = monthKey.split("-")
                    set(parts[0].toInt(), parts[1].toInt() - 1, (5 + (index % 14)).coerceAtMost(28), 11, 15)
                }

                if (monthKey !in seed.unpaidMonths) {
                    paymentLogs += PaymentLogEntity(
                        institutionId = institutionId,
                        studentId = studentId,
                        monthKey = monthKey,
                        amount = monthTotal,
                        mode = seed.paymentMode,
                        receiptNo = "RCP-${receiptSeq++}",
                        referenceNote = when (seed.paymentMode) {
                            "UPI" -> "UPI/6342${receiptSeq}"
                            "BANK" -> "NEFT-${receiptSeq}"
                            "CHEQUE" -> "CHQ-40${index}1"
                            else -> "Counter receipt"
                        },
                        paidDate = cal.timeInMillis,
                        createdAt = cal.timeInMillis
                    )
                } else if (monthKey == "2026-12" && seed.partialDecPaid > 0) {
                    paymentLogs += PaymentLogEntity(
                        institutionId = institutionId,
                        studentId = studentId,
                        monthKey = monthKey,
                        amount = seed.partialDecPaid,
                        mode = seed.paymentMode,
                        receiptNo = "RCP-${receiptSeq++}",
                        referenceNote = "Part payment received",
                        paidDate = cal.timeInMillis,
                        createdAt = cal.timeInMillis
                    )
                }
            }
        }

        dao.insertFeeRecords(feeRecords)
        dao.insertPayments(paymentLogs)

        val currentSettings = dao.getSettingsOnce()
        dao.upsertSettings(
            (currentSettings ?: AppSettingsEntity()).copy(
                id = 1,
                gasWebAppUrl = currentSettings?.gasWebAppUrl?.ifBlank { AppSettingsEntity.DEFAULT_GAS_WEB_APP_URL }
                    ?: AppSettingsEntity.DEFAULT_GAS_WEB_APP_URL,
                selectedMonth = "2026-12",
                sampleInitialized = true
            )
        )

        if (dao.getLatestAdminUpdateOnce() == null) {
            dao.insertAdminUpdate(
                AdminUpdateEntity(
                    version = "1.0.0",
                    title = "Q3 Fee Collection Drive Open",
                    releaseNotes = "Offline ledger active with institution login, Principal/Cashier role access, WhatsApp overdue queue & CSV backup.",
                    forceUpdate = false,
                    bannerMessage = "Term-2 fee reminders are active — check the Overdue tab to review the WhatsApp send queue.",
                    isActive = true,
                    isDismissed = false,
                    publishedAt = now
                )
            )
        }
    }
}
