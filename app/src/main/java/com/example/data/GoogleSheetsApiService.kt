package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class GoogleUserProfile(
    val subjectId: String,
    val email: String,
    val displayName: String
)

data class SchoolSheetInfo(
    val spreadsheetId: String,
    val spreadsheetUrl: String,
    val title: String,
    val wasCreatedNew: Boolean
)

data class SheetPullResult(
    val classSections: List<ClassSectionEntity>,
    val students: List<StudentEntity>,
    val feeRecords: List<FeeRecordEntity>,
    val payments: List<PaymentLogEntity>,
    val schoolName: String?
)

/**
 * Direct Google Workspace client (OAuth UserInfo + Drive v3 `drive.file` + Sheets API v4).
 * Each institution gets its own private Google Sheet inside its own Google Drive —
 * completely eliminating cross-school data mix-ups.
 */
class GoogleSheetsApiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val tabNames = listOf("Students", "Classes", "Fee_Records", "Payments", "Meta")

    suspend fun fetchUserInfo(accessToken: String): Result<GoogleUserProfile> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://www.googleapis.com/oauth2/v3/userinfo")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Could not read Google account profile (HTTP ${response.code})")
                    )
                }
                val json = JSONObject(response.body?.string().orEmpty())
                val email = json.optString("email").trim().lowercase()
                if (email.isBlank() || !email.contains("@")) {
                    return@withContext Result.failure(IllegalStateException("Google account email not available"))
                }
                val sub = json.optString("sub").trim()
                val name = json.optString("name").trim().ifBlank { email.substringBefore("@") }
                Result.success(GoogleUserProfile(sub, email, name))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Finds an existing FeeLedger spreadsheet created by this app inside the user's own Drive
     * (using `drive.file` scope + appProperties marker), or automatically creates a brand-new one.
     */
    suspend fun findOrCreateSchoolSpreadsheet(
        accessToken: String,
        schoolName: String,
        ownerEmail: String
    ): Result<SchoolSheetInfo> = withContext(Dispatchers.IO) {
        try {
            val safeEmail = escapeDriveQueryValue(ownerEmail.trim().lowercase())
            val query = "mimeType='application/vnd.google-apps.spreadsheet' and trashed=false " +
                "and appProperties has { key='feeledger_owner' and value='$safeEmail' }"
            val encodedQ = URLEncoder.encode(query, "UTF-8")
            val searchReq = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/files?q=$encodedQ&fields=files(id,name,webViewLink)&pageSize=5")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            client.newCall(searchReq).execute().use { res ->
                if (res.isSuccessful) {
                    val files = JSONObject(res.body?.string().orEmpty()).optJSONArray("files")
                    if (files != null && files.length() > 0) {
                        val existing = files.getJSONObject(0)
                        val id = existing.optString("id")
                        val name = existing.optString("name")
                        if (id.isNotBlank()) {
                            val link = existing.optString("webViewLink")
                                .ifBlank { "https://docs.google.com/spreadsheets/d/$id/edit" }
                            return@withContext Result.success(SchoolSheetInfo(id, link, name, wasCreatedNew = false))
                        }
                    }
                }
            }

            // Create brand-new private spreadsheet inside the school's own Drive
            val cleanSchool = schoolName.trim().ifBlank { ownerEmail.substringBefore("@") }
            val sheetTitle = "FeeLedger - $cleanSchool"
            val createBody = JSONObject().apply {
                put("properties", JSONObject().put("title", sheetTitle))
                put("sheets", JSONArray().apply {
                    tabNames.forEachIndexed { idx, tab ->
                        put(JSONObject().apply {
                            put("properties", JSONObject().apply {
                                put("sheetId", idx + 1)
                                put("title", tab)
                            })
                        })
                    }
                })
            }

            val createReq = Request.Builder()
                .url("https://sheets.googleapis.com/v4/spreadsheets")
                .header("Authorization", "Bearer $accessToken")
                .post(createBody.toString().toRequestBody(jsonMediaType))
                .build()

            val (newId, newUrl) = client.newCall(createReq).execute().use { res ->
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Could not create Google Sheet (HTTP ${res.code})")
                    )
                }
                val json = JSONObject(res.body?.string().orEmpty())
                val id = json.optString("spreadsheetId")
                val url = json.optString("spreadsheetUrl")
                    .ifBlank { "https://docs.google.com/spreadsheets/d/$id/edit" }
                id to url
            }

            // Tag file with appProperties so future logins reconnect to this exact sheet
            val patchBody = JSONObject().apply {
                put("appProperties", JSONObject().apply {
                    put("feeledger_app", "true")
                    put("feeledger_owner", ownerEmail.trim().lowercase())
                })
            }
            val patchReq = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/files/$newId")
                .header("Authorization", "Bearer $accessToken")
                .patch(patchBody.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(patchReq).execute().close()

            // Write initial formatted header rows
            writeInitialHeaders(accessToken, newId, cleanSchool, ownerEmail)

            Result.success(SchoolSheetInfo(newId, newUrl, sheetTitle, wasCreatedNew = true))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun writeInitialHeaders(accessToken: String, spreadsheetId: String, schoolName: String, ownerEmail: String) {
        val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val data = JSONArray().apply {
            put(valueRange("Students!A1:I1", listOf(listOf(
                "Student Name", "Parent Name", "Mobile Number", "Class", "Section",
                "Roll Number", "Payer Type", "Monthly Fee", "Red List Alert"
            ))))
            put(valueRange("Classes!A1:D1", listOf(listOf(
                "Class Name", "Section", "Default Monthly Fee", "Class Teacher"
            ))))
            put(valueRange("Fee_Records!A1:H1", listOf(listOf(
                "Month", "Student Key", "Student Name", "Class", "Title", "Category", "Amount", "Due Date"
            ))))
            put(valueRange("Payments!A1:H1", listOf(listOf(
                "Month", "Student Key", "Student Name", "Amount", "Mode", "Receipt No", "Note", "Paid Date"
            ))))
            put(valueRange("Meta!A1:B4", listOf(
                listOf("Key", "Value"),
                listOf("School Name", schoolName),
                listOf("Owner Gmail", ownerEmail),
                listOf("Last Synced", nowStr)
            )))
        }
        val body = JSONObject().apply {
            put("valueInputOption", "RAW")
            put("data", data)
        }
        val req = Request.Builder()
            .url("https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values:batchUpdate")
            .header("Authorization", "Bearer $accessToken")
            .post(body.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().close()
    }

    suspend fun pushAllToSheet(
        accessToken: String,
        spreadsheetId: String,
        institution: InstitutionEntity,
        classSections: List<ClassSectionEntity>,
        students: List<StudentEntity>,
        fees: List<FeeRecordEntity>,
        payments: List<PaymentLogEntity>
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val studentById = students.associateBy { it.id }
            val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

            // Clear existing rows first so removed records don't linger
            val clearBody = JSONObject().apply {
                put("ranges", JSONArray(listOf(
                    "Students!A1:I5000",
                    "Classes!A1:D500",
                    "Fee_Records!A1:H10000",
                    "Payments!A1:H10000",
                    "Meta!A1:B10"
                )))
            }
            val clearReq = Request.Builder()
                .url("https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values:batchClear")
                .header("Authorization", "Bearer $accessToken")
                .post(clearBody.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(clearReq).execute().use { clearRes ->
                if (!clearRes.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Could not prepare sheet for sync (HTTP ${clearRes.code})")
                    )
                }
            }

            val studentRows = mutableListOf(
                listOf("Student Name", "Parent Name", "Mobile Number", "Class", "Section", "Roll Number", "Payer Type", "Monthly Fee", "Red List Alert", "Admission No")
            )
            students.forEach { st ->
                studentRows.add(listOf(
                    sanitizeCell(st.name),
                    sanitizeCell(st.parentName),
                    sanitizeCell(st.mobileNumber),
                    sanitizeCell(st.className),
                    sanitizeCell(st.section),
                    sanitizeCell(st.rollNumber),
                    sanitizeCell(st.payerType),
                    st.monthlyFee.toInt().toString(),
                    if (st.redListSelected) "YES" else "NO",
                    sanitizeCell(st.admissionNumber)
                ))
            }

            val classRows = mutableListOf(
                listOf("Class Name", "Section", "Default Monthly Fee", "Class Teacher")
            )
            classSections.forEach { cs ->
                classRows.add(listOf(
                    sanitizeCell(cs.className),
                    sanitizeCell(cs.section),
                    cs.defaultMonthlyFee.toInt().toString(),
                    sanitizeCell(cs.classTeacher)
                ))
            }

            val feeRows = mutableListOf(
                listOf("Month", "Student Key", "Student Name", "Class", "Title", "Category", "Amount", "Due Date")
            )
            fees.forEach { f ->
                val st = studentById[f.studentId] ?: return@forEach
                feeRows.add(listOf(
                    sanitizeCell(f.monthKey),
                    studentKey(st),
                    sanitizeCell(st.name),
                    sanitizeCell("${st.className}-${st.section}"),
                    sanitizeCell(f.title),
                    sanitizeCell(f.category),
                    f.amount.toInt().toString(),
                    sanitizeCell(f.dueDate)
                ))
            }

            val payRows = mutableListOf(
                listOf("Month", "Student Key", "Student Name", "Amount", "Mode", "Receipt No", "Note", "Paid Date")
            )
            payments.forEach { p ->
                val st = studentById[p.studentId] ?: return@forEach
                payRows.add(listOf(
                    sanitizeCell(p.monthKey),
                    studentKey(st),
                    sanitizeCell(st.name),
                    p.amount.toInt().toString(),
                    sanitizeCell(p.mode),
                    sanitizeCell(p.receiptNo),
                    sanitizeCell(p.referenceNote),
                    p.paidDate.toString()
                ))
            }

            val metaRows = listOf(
                listOf("Key", "Value"),
                listOf("School Name", sanitizeCell(institution.institutionName)),
                listOf("School Code", sanitizeCell(institution.institutionCode)),
                listOf("Owner Gmail", sanitizeCell(institution.email)),
                listOf("Last Synced", dateFmt.format(Date()))
            )

            val batchBody = JSONObject().apply {
                put("valueInputOption", "RAW")
                put("data", JSONArray().apply {
                    put(valueRange("Students!A1", studentRows))
                    put(valueRange("Classes!A1", classRows))
                    put(valueRange("Fee_Records!A1", feeRows))
                    put(valueRange("Payments!A1", payRows))
                    put(valueRange("Meta!A1", metaRows))
                })
            }

            val req = Request.Builder()
                .url("https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values:batchUpdate")
                .header("Authorization", "Bearer $accessToken")
                .post(batchBody.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Google Sheet upload failed (HTTP ${res.code})")
                    )
                }
                Result.success("Saved ${students.size} students, ${classSections.size} classes & ${payments.size} payments to your Google Sheet")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pullAllFromSheet(
        accessToken: String,
        spreadsheetId: String,
        institutionId: Long,
        defaultCountryCode: String
    ): Result<SheetPullResult> = withContext(Dispatchers.IO) {
        try {
            val ranges = listOf(
                "Students!A2:J5000",
                "Classes!A2:D500",
                "Fee_Records!A2:H10000",
                "Payments!A2:H10000",
                "Meta!A2:B10"
            ).joinToString("&") { "ranges=${URLEncoder.encode(it, "UTF-8")}" }

            val req = Request.Builder()
                .url("https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values:batchGet?$ranges")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Google Sheet download failed (HTTP ${res.code})")
                    )
                }
                val json = JSONObject(res.body?.string().orEmpty())
                val vrArr = json.optJSONArray("valueRanges") ?: JSONArray()

                fun rowsAt(idx: Int): List<List<String>> {
                    val values = vrArr.optJSONObject(idx)?.optJSONArray("values") ?: return emptyList()
                    return (0 until values.length()).map { r ->
                        val arr = values.optJSONArray(r) ?: JSONArray()
                        (0 until arr.length()).map { c -> arr.optString(c, "").trim() }
                    }
                }

                val studentRows = rowsAt(0)
                val classRows = rowsAt(1)
                val feeRows = rowsAt(2)
                val payRows = rowsAt(3)
                val metaRows = rowsAt(4)

                val schoolName = metaRows.firstOrNull { it.getOrNull(0).equals("School Name", ignoreCase = true) }
                    ?.getOrNull(1)?.takeIf { it.isNotBlank() }

                val classSections = classRows.mapNotNull { r ->
                    val cls = r.getOrNull(0).orEmpty()
                    if (cls.isBlank()) return@mapNotNull null
                    ClassSectionEntity(
                        institutionId = institutionId,
                        className = cls,
                        section = r.getOrNull(1).orEmpty().uppercase().ifBlank { "A" },
                        defaultMonthlyFee = r.getOrNull(2)?.toDoubleOrNull()?.takeIf { it > 0 } ?: 2000.0,
                        classTeacher = r.getOrNull(3).orEmpty()
                    )
                }

                val students = mutableListOf<StudentEntity>()
                val keyToTempId = mutableMapOf<String, Long>()
                studentRows.forEachIndexed { idx, r ->
                    val name = r.getOrNull(0).orEmpty()
                    if (name.isBlank()) return@forEachIndexed
                    val cls = r.getOrNull(3).orEmpty().ifBlank { "Class 1" }
                    val sec = r.getOrNull(4).orEmpty().uppercase().ifBlank { "A" }
                    val roll = r.getOrNull(5).orEmpty().ifBlank { "${idx + 1}" }
                    val tempId = (students.size + 1).toLong()
                    val st = StudentEntity(
                        id = 0,
                        institutionId = institutionId,
                        name = name,
                        parentName = r.getOrNull(1).orEmpty().ifBlank { "Parent of $name" },
                        mobileNumber = r.getOrNull(2).orEmpty().filter { it.isDigit() }.takeLast(10).ifBlank { "9800000000" },
                        countryCode = defaultCountryCode,
                        className = cls,
                        section = sec,
                        rollNumber = roll,
                        admissionNumber = r.getOrNull(9).orEmpty(),
                        payerType = if (r.getOrNull(6).orEmpty().uppercase().contains("IRREG")) "IRREGULAR" else "REGULAR",
                        monthlyFee = r.getOrNull(7)?.toDoubleOrNull()?.takeIf { it > 0 } ?: 2000.0,
                        redListSelected = !r.getOrNull(8).orEmpty().equals("NO", ignoreCase = true)
                    )
                    students.add(st)
                    keyToTempId[studentKey(st)] = tempId
                }

                val fees = feeRows.mapNotNull { r ->
                    val mk = r.getOrNull(0).orEmpty()
                    val sKey = r.getOrNull(1).orEmpty()
                    val sid = keyToTempId[sKey] ?: return@mapNotNull null
                    val amt = r.getOrNull(6)?.toDoubleOrNull() ?: return@mapNotNull null
                    FeeRecordEntity(
                        institutionId = institutionId,
                        studentId = sid,
                        monthKey = mk.ifBlank { "2026-12" },
                        title = r.getOrNull(4).orEmpty().ifBlank { "Tuition Fee" },
                        category = r.getOrNull(5).orEmpty().ifBlank { "TUITION" },
                        amount = amt,
                        dueDate = r.getOrNull(7).orEmpty()
                    )
                }

                val payments = payRows.mapNotNull { r ->
                    val mk = r.getOrNull(0).orEmpty()
                    val sKey = r.getOrNull(1).orEmpty()
                    val sid = keyToTempId[sKey] ?: return@mapNotNull null
                    val amt = r.getOrNull(3)?.toDoubleOrNull() ?: return@mapNotNull null
                    PaymentLogEntity(
                        institutionId = institutionId,
                        studentId = sid,
                        monthKey = mk.ifBlank { "2026-12" },
                        amount = amt,
                        mode = r.getOrNull(4).orEmpty().ifBlank { "CASH" },
                        receiptNo = r.getOrNull(5).orEmpty().ifBlank { "GS-RCP" },
                        referenceNote = r.getOrNull(6).orEmpty(),
                        paidDate = r.getOrNull(7)?.toLongOrNull() ?: System.currentTimeMillis()
                    )
                }

                Result.success(SheetPullResult(classSections, students, fees, payments, schoolName))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun studentKey(st: StudentEntity): String =
        "${st.className.lowercase()}|${st.section.lowercase()}|${st.rollNumber.lowercase()}|${st.name.lowercase()}"

    private fun valueRange(range: String, rows: List<List<String>>): JSONObject {
        return JSONObject().apply {
            put("range", range)
            put("values", JSONArray().apply {
                rows.forEach { r -> put(JSONArray(r)) }
            })
        }
    }

    private fun sanitizeCell(value: String): String {
        val t = value.trim()
        // Neutralize spreadsheet formula triggers on user-entered text
        return if (t.isNotEmpty() && (t[0] == '=' || t[0] == '+' || t[0] == '@' || t[0] == '\t' || t[0] == '\r')) {
            "'$t"
        } else {
            t
        }
    }

    private fun escapeDriveQueryValue(v: String): String =
        v.replace("\\", "\\\\").replace("'", "\\'")
}
