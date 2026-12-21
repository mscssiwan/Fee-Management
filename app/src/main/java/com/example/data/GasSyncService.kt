package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SyncPayload(
    val institutions: List<InstitutionEntity>,
    val staffAccounts: List<StaffAccountEntity>,
    val classSections: List<ClassSectionEntity> = emptyList(),
    val students: List<StudentEntity>,
    val feeRecords: List<FeeRecordEntity>,
    val payments: List<PaymentLogEntity>,
    val latestUpdate: AdminUpdateEntity?,
    val schoolName: String?
)

class GasSyncService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun pullFromGas(webAppUrl: String): Result<SyncPayload> = withContext(Dispatchers.IO) {
        try {
            val trimmed = webAppUrl.trim()
            if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
                return@withContext Result.failure(IllegalArgumentException("Enter a valid https:// Apps Script URL"))
            }
            val sep = if (trimmed.contains("?")) "&" else "?"
            val request = Request.Builder()
                .url("${trimmed}${sep}action=getAll")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Server returned HTTP ${response.code}"))
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank() || !body.trim().startsWith("{")) {
                    return@withContext Result.failure(IllegalStateException("Response is not valid JSON. Check doGet() deployment permissions."))
                }
                val json = JSONObject(body)
                Result.success(parsePayload(json))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pushToGas(
        webAppUrl: String,
        settings: AppSettingsEntity,
        institutions: List<InstitutionEntity>,
        staffAccounts: List<StaffAccountEntity>,
        students: List<StudentEntity>,
        fees: List<FeeRecordEntity>,
        payments: List<PaymentLogEntity>,
        latestUpdate: AdminUpdateEntity?,
        classSections: List<ClassSectionEntity> = emptyList()
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val trimmed = webAppUrl.trim()
            if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
                return@withContext Result.failure(IllegalArgumentException("Enter a valid https:// Apps Script URL"))
            }
            val root = JSONObject().apply {
                put("action", "syncAll")
                put("schoolName", settings.schoolName)
                put("exportedAt", System.currentTimeMillis())
                put("institutions", JSONArray().apply {
                    institutions.forEach { inst ->
                        put(JSONObject().apply {
                            put("id", inst.id)
                            put("institutionName", inst.institutionName)
                            put("institutionCode", inst.institutionCode)
                            put("email", inst.email)
                            put("mobile", inst.mobile)
                            put("adminUserId", inst.adminUserId)
                            put("adminPasswordHash", inst.adminPasswordHash)
                            put("adminPasswordSalt", inst.adminPasswordSalt)
                            put("recoveryQuestion", inst.recoveryQuestion)
                            put("recoveryAnswerHash", inst.recoveryAnswerHash)
                            put("recoveryAnswerSalt", inst.recoveryAnswerSalt)
                        })
                    }
                })
                put("staffAccounts", JSONArray().apply {
                    staffAccounts.forEach { stf ->
                        put(JSONObject().apply {
                            put("id", stf.id)
                            put("institutionId", stf.institutionId)
                            put("fullName", stf.fullName)
                            put("role", stf.role)
                            put("userId", stf.userId)
                            put("passwordHash", stf.passwordHash)
                            put("passwordSalt", stf.passwordSalt)
                            put("isActive", stf.isActive)
                        })
                    }
                })
                put("classSections", JSONArray().apply {
                    classSections.forEach { cs ->
                        put(JSONObject().apply {
                            put("id", cs.id)
                            put("institutionId", cs.institutionId)
                            put("className", cs.className)
                            put("section", cs.section)
                            put("defaultMonthlyFee", cs.defaultMonthlyFee)
                            put("classTeacher", cs.classTeacher)
                        })
                    }
                })
                put("students", JSONArray().apply {
                    students.forEach { st ->
                        put(JSONObject().apply {
                            put("id", st.id)
                            put("institutionId", st.institutionId)
                            put("name", st.name)
                            put("parentName", st.parentName)
                            put("mobileNumber", st.mobileNumber)
                            put("countryCode", st.countryCode)
                            put("className", st.className)
                            put("section", st.section)
                            put("rollNumber", st.rollNumber)
                            put("payerType", st.payerType)
                            put("redListSelected", st.redListSelected)
                            put("monthlyFee", st.monthlyFee)
                        })
                    }
                })
                put("feeRecords", JSONArray().apply {
                    fees.forEach { f ->
                        put(JSONObject().apply {
                            put("id", f.id)
                            put("institutionId", f.institutionId)
                            put("studentId", f.studentId)
                            put("monthKey", f.monthKey)
                            put("title", f.title)
                            put("amount", f.amount)
                            put("category", f.category)
                            put("dueDate", f.dueDate)
                        })
                    }
                })
                put("payments", JSONArray().apply {
                    payments.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("institutionId", p.institutionId)
                            put("studentId", p.studentId)
                            put("monthKey", p.monthKey)
                            put("amount", p.amount)
                            put("mode", p.mode)
                            put("receiptNo", p.receiptNo)
                            put("referenceNote", p.referenceNote)
                            put("paidDate", p.paidDate)
                        })
                    }
                })
                if (latestUpdate != null) {
                    put("latestUpdate", JSONObject().apply {
                        put("version", latestUpdate.version)
                        put("title", latestUpdate.title)
                        put("releaseNotes", latestUpdate.releaseNotes)
                        put("forceUpdate", latestUpdate.forceUpdate)
                        put("bannerMessage", latestUpdate.bannerMessage)
                        put("publishedAt", latestUpdate.publishedAt)
                    })
                }
            }

            val request = Request.Builder()
                .url(trimmed)
                .post(root.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Server returned HTTP ${response.code}"))
                }
                Result.success("Synced ${institutions.size} school(s), ${staffAccounts.size} staff, ${students.size} students & ${payments.size} payments")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parsePayload(rawJson: JSONObject): SyncPayload {
        val json = rawJson.optJSONObject("data") ?: rawJson

        val institutions = mutableListOf<InstitutionEntity>()
        val instArr = json.optJSONArray("institutions")
        if (instArr != null) {
            for (i in 0 until instArr.length()) {
                val o = instArr.getJSONObject(i)
                institutions += InstitutionEntity(
                    id = o.optLong("id", 0L),
                    institutionName = o.optString("institutionName"),
                    institutionCode = o.optString("institutionCode"),
                    email = o.optString("email"),
                    mobile = o.optString("mobile"),
                    adminUserId = o.optString("adminUserId"),
                    adminPasswordHash = o.optString("adminPasswordHash"),
                    adminPasswordSalt = o.optString("adminPasswordSalt"),
                    recoveryQuestion = o.optString("recoveryQuestion"),
                    recoveryAnswerHash = o.optString("recoveryAnswerHash"),
                    recoveryAnswerSalt = o.optString("recoveryAnswerSalt")
                )
            }
        }

        val staffAccounts = mutableListOf<StaffAccountEntity>()
        val staffArr = json.optJSONArray("staffAccounts")
        if (staffArr != null) {
            for (i in 0 until staffArr.length()) {
                val o = staffArr.getJSONObject(i)
                staffAccounts += StaffAccountEntity(
                    id = o.optLong("id", 0L),
                    institutionId = o.optLong("institutionId", AppSettingsEntity.DEMO_INSTITUTION_ID),
                    fullName = o.optString("fullName"),
                    role = o.optString("role", AppSettingsEntity.ROLE_CASHIER),
                    userId = o.optString("userId"),
                    passwordHash = o.optString("passwordHash"),
                    passwordSalt = o.optString("passwordSalt"),
                    isActive = o.optBoolean("isActive", true)
                )
            }
        }

        val classSections = mutableListOf<ClassSectionEntity>()
        val csArr = json.optJSONArray("classSections")
        if (csArr != null) {
            for (i in 0 until csArr.length()) {
                val o = csArr.getJSONObject(i)
                classSections += ClassSectionEntity(
                    id = o.optLong("id", 0L),
                    institutionId = o.optLong("institutionId", AppSettingsEntity.DEMO_INSTITUTION_ID),
                    className = o.optString("className", "Class 1"),
                    section = o.optString("section", "A"),
                    defaultMonthlyFee = o.optDouble("defaultMonthlyFee", 2000.0),
                    classTeacher = o.optString("classTeacher", "")
                )
            }
        }

        val students = mutableListOf<StudentEntity>()
        val stArr = json.optJSONArray("students")
        if (stArr != null) {
            for (i in 0 until stArr.length()) {
                val o = stArr.getJSONObject(i)
                students += StudentEntity(
                    id = o.optLong("id", 0L),
                    institutionId = o.optLong("institutionId", AppSettingsEntity.DEMO_INSTITUTION_ID),
                    name = o.optString("name"),
                    parentName = o.optString("parentName"),
                    mobileNumber = o.optString("mobileNumber"),
                    countryCode = o.optString("countryCode", "91"),
                    className = o.optString("className", "Class 1"),
                    section = o.optString("section", "A"),
                    rollNumber = o.optString("rollNumber", "1"),
                    payerType = o.optString("payerType", "REGULAR"),
                    redListSelected = o.optBoolean("redListSelected", true),
                    monthlyFee = o.optDouble("monthlyFee", 2000.0)
                )
            }
        }

        val fees = mutableListOf<FeeRecordEntity>()
        val fArr = json.optJSONArray("feeRecords")
        if (fArr != null) {
            for (i in 0 until fArr.length()) {
                val o = fArr.getJSONObject(i)
                fees += FeeRecordEntity(
                    id = o.optLong("id", 0L),
                    institutionId = o.optLong("institutionId", AppSettingsEntity.DEMO_INSTITUTION_ID),
                    studentId = o.optLong("studentId"),
                    monthKey = o.optString("monthKey", "2026-12"),
                    title = o.optString("title", "Tuition Fee"),
                    amount = o.optDouble("amount", 0.0),
                    category = o.optString("category", "TUITION"),
                    dueDate = o.optString("dueDate", "")
                )
            }
        }

        val payments = mutableListOf<PaymentLogEntity>()
        val pArr = json.optJSONArray("payments")
        if (pArr != null) {
            for (i in 0 until pArr.length()) {
                val o = pArr.getJSONObject(i)
                payments += PaymentLogEntity(
                    id = o.optLong("id", 0L),
                    institutionId = o.optLong("institutionId", AppSettingsEntity.DEMO_INSTITUTION_ID),
                    studentId = o.optLong("studentId"),
                    monthKey = o.optString("monthKey", "2026-12"),
                    amount = o.optDouble("amount", 0.0),
                    mode = o.optString("mode", "CASH"),
                    receiptNo = o.optString("receiptNo", "RCP-SYNC"),
                    referenceNote = o.optString("referenceNote", ""),
                    paidDate = o.optLong("paidDate", System.currentTimeMillis())
                )
            }
        }

        val updateObj = json.optJSONObject("latestUpdate")
        val latestUpdate = updateObj?.let {
            AdminUpdateEntity(
                version = it.optString("version", "1.0.0"),
                title = it.optString("title", "Update Available"),
                releaseNotes = it.optString("releaseNotes", ""),
                forceUpdate = it.optBoolean("forceUpdate", false),
                bannerMessage = it.optString("bannerMessage", ""),
                isActive = true,
                isDismissed = false,
                publishedAt = it.optLong("publishedAt", System.currentTimeMillis())
            )
        }

        val schoolName = json.optString("schoolName").takeIf { it.isNotBlank() }
        return SyncPayload(institutions, staffAccounts, classSections, students, fees, payments, latestUpdate, schoolName)
    }
}
