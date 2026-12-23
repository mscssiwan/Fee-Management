package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Generic parsed spreadsheet table from .xlsx, .csv, or Google Sheets CSV export.
 */
data class RawSheetData(
    val sourceLabel: String,
    val headers: List<String>,
    val rows: List<List<String>>
) {
    val columnCount: Int get() = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0)
}

/**
 * Editable mapping from spreadsheet column indices to FeeLedger student fields.
 * A value of -1 means "not mapped / use default".
 */
data class ColumnMapping(
    val nameCol: Int = -1,
    val classCol: Int = -1,
    val sectionCol: Int = -1,
    val rollCol: Int = -1,
    val parentCol: Int = -1,
    val mobileCol: Int = -1,
    val feeCol: Int = -1,
    val paidCol: Int = -1,
    val dueCol: Int = -1,
    val payerTypeCol: Int = -1,
    val admissionCol: Int = -1
) {
    companion object {
        fun autoDetect(headers: List<String>): ColumnMapping {
            val lower = headers.map { it.trim().lowercase() }
            fun find(keywords: List<String>, exclude: List<String> = emptyList()): Int {
                for (kw in keywords) {
                    val idx = lower.indexOfFirst { h ->
                        h.contains(kw) && exclude.none { h.contains(it) }
                    }
                    if (idx >= 0) return idx
                }
                return -1
            }

            val nameIdx = find(
                listOf("student name", "pupil", "student", "beta", "learner", "name"),
                exclude = listOf("parent", "father", "mother", "guardian", "school", "class", "teacher")
            )
            val parentIdx = find(listOf("parent name", "parent", "father", "guardian", "mother", "pita", "abhibhavak"))
            val mobileIdx = find(listOf("whatsapp", "mobile", "phone", "contact", "mob", "number", "tel"))
            val classIdx = find(listOf("class", "grade", "std", "standard", "kaksha"))
            val secIdx = find(listOf("section", "sec", "div", "batch"))
            val admIdx = find(listOf("admission", "adm no", "adm.", "adm", "reg no", "registration", "scholar"))
            val rollIdx = find(listOf("roll", "sr"), exclude = listOf("adm", "admission"))
            val feeIdx = find(listOf("monthly fee", "tuition", "monthly", "fee", "fees", "amount", "shulk"))
            val paidIdx = find(listOf("month paid", "paid", "received", "collected", "jama"))
            val dueIdx = find(listOf("total due", "pending", "balance", "due", "baki", "overdue"))
            val payerIdx = find(listOf("payer", "regular", "status", "type"))

            return ColumnMapping(
                nameCol = nameIdx,
                classCol = classIdx,
                sectionCol = secIdx,
                rollCol = rollIdx,
                parentCol = parentIdx,
                mobileCol = mobileIdx,
                feeCol = feeIdx,
                paidCol = paidIdx,
                dueCol = dueIdx,
                payerTypeCol = payerIdx,
                admissionCol = admIdx
            )
        }
    }
}

/**
 * Pure-Kotlin MS Excel (.xlsx) reader & writer using Android's built-in Zip + XmlPullParser.
 * Zero heavy third-party dependencies.
 */
object XlsxHelper {

    private val templateHeaders = listOf(
        "Student Name",
        "Parent Name",
        "Mobile Number",
        "Class",
        "Section",
        "Roll Number",
        "Payer Type",
        "Monthly Fee",
        "Month Paid",
        "Total Due"
    )

    suspend fun readRawSheetFromUri(
        context: Context,
        uri: Uri,
        fileName: String
    ): Result<RawSheetData> = withContext(Dispatchers.IO) {
        try {
            val lowerName = fileName.lowercase()
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("Unable to open selected file"))

            input.use { stream ->
                if (lowerName.endsWith(".xlsx")) {
                    parseXlsxStream(stream, fileName)
                } else {
                    val bytes = stream.readBytes()
                    // Detect ZIP magic bytes (PK\x03\x04) in case filename lacks .xlsx extension
                    if (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
                        parseXlsxStream(bytes.inputStream(), fileName)
                    } else {
                        val rawText = bytes.toString(Charsets.UTF_8)
                        val table = CsvHelper.parseRawTable(rawText, fileName)
                        if (table.headers.isEmpty() && table.rows.isEmpty()) {
                            Result.failure(IllegalArgumentException("The selected CSV file is empty"))
                        } else {
                            Result.success(table)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseXlsxStream(input: InputStream, sourceLabel: String): Result<RawSheetData> {
        return try {
            var sharedStringsXml: ByteArray? = null
            var sheet1Xml: ByteArray? = null
            var firstWorksheetXml: ByteArray? = null

            ZipInputStream(input).use { zip ->
                var entry: ZipEntry? = zip.nextEntry
                while (entry != null) {
                    val name = entry.name.replace('\\', '/')
                    when {
                        name.equals("xl/sharedStrings.xml", ignoreCase = true) -> {
                            sharedStringsXml = zip.readBytes()
                        }
                        name.equals("xl/worksheets/sheet1.xml", ignoreCase = true) -> {
                            sheet1Xml = zip.readBytes()
                        }
                        firstWorksheetXml == null && name.startsWith("xl/worksheets/sheet", ignoreCase = true) && name.endsWith(".xml", ignoreCase = true) -> {
                            firstWorksheetXml = zip.readBytes()
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }

            val targetSheet = sheet1Xml ?: firstWorksheetXml
                ?: return Result.failure(IllegalArgumentException("No worksheet found inside this Excel (.xlsx) file"))

            val sharedStrings = if (sharedStringsXml != null) {
                parseSharedStrings(sharedStringsXml!!)
            } else {
                emptyList()
            }

            val parsedRows = parseWorksheetXml(targetSheet, sharedStrings)
                .filter { row -> row.any { it.isNotBlank() } }

            if (parsedRows.isEmpty()) {
                return Result.failure(IllegalArgumentException("The Excel worksheet is empty"))
            }

            val maxCols = parsedRows.maxOfOrNull { it.size } ?: 0
            val padded = parsedRows.map { row ->
                if (row.size < maxCols) row + List(maxCols - row.size) { "" } else row
            }

            val firstRow = padded.first()
            val looksLikeHeader = firstRow.any { cell ->
                val l = cell.trim().lowercase()
                l.contains("name") || l.contains("student") || l.contains("class") ||
                    l.contains("roll") || l.contains("mobile") || l.contains("fee") || l.contains("parent")
            }

            val headers = if (looksLikeHeader) {
                firstRow.mapIndexed { idx, h -> h.trim().ifBlank { "Column ${idx + 1}" } }
            } else {
                List(maxCols) { idx -> "Column ${idx + 1}" }
            }
            val dataRows = if (looksLikeHeader) padded.drop(1) else padded

            Result.success(RawSheetData(sourceLabel, headers, dataRows))
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Could not read Excel file: ${e.message}"))
        }
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }.newPullParser()
        parser.setInput(xmlBytes.inputStream(), "UTF-8")

        var inSi = false
        var inText = false
        val current = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> {
                            inSi = true
                            current.clear()
                        }
                        "t" -> if (inSi) inText = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inSi && inText) {
                        current.append(parser.text.orEmpty())
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "t" -> inText = false
                        "si" -> {
                            list.add(current.toString())
                            inSi = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseWorksheetXml(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }.newPullParser()
        parser.setInput(xmlBytes.inputStream(), "UTF-8")

        var currentRow = mutableMapOf<Int, String>()
        var currentColIdx = -1
        var currentCellType = ""
        var inValue = false
        var inInlineText = false
        val cellText = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> currentRow = mutableMapOf()
                        "c" -> {
                            val ref = parser.getAttributeValue(null, "r")
                            currentColIdx = if (ref != null) cellRefToColIndex(ref) else (currentRow.keys.maxOrNull()?.plus(1) ?: 0)
                            currentCellType = parser.getAttributeValue(null, "t").orEmpty()
                            cellText.clear()
                        }
                        "v" -> inValue = true
                        "t" -> if (currentCellType == "inlineStr") inInlineText = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inValue || inInlineText) {
                        cellText.append(parser.text.orEmpty())
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "v" -> inValue = false
                        "t" -> inInlineText = false
                        "c" -> {
                            if (currentColIdx >= 0) {
                                val raw = cellText.toString()
                                val resolved = when (currentCellType) {
                                    "s" -> raw.trim().toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                                    "b" -> if (raw.trim() == "1") "TRUE" else "FALSE"
                                    else -> cleanNumericString(raw)
                                }
                                currentRow[currentColIdx] = resolved.trim()
                            }
                            currentColIdx = -1
                        }
                        "row" -> {
                            if (currentRow.isNotEmpty()) {
                                val maxCol = currentRow.keys.maxOrNull() ?: -1
                                val rowList = MutableList(maxCol + 1) { idx -> currentRow[idx].orEmpty() }
                                rows.add(rowList)
                            }
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun cleanNumericString(raw: String): String {
        val trimmed = raw.trim()
        // Excel stores 9876543210 or 2500 as "9876543210.0" or "9.87654321E9"
        if (trimmed.matches(Regex("""^-?\d+\.0+$"""))) {
            return trimmed.substringBefore('.')
        }
        if (trimmed.contains('E', ignoreCase = true)) {
            val bd = trimmed.toBigDecimalOrNull()
            if (bd != null && bd.scale() <= 4) {
                return bd.stripTrailingZeros().toPlainString()
            }
        }
        return trimmed
    }

    private fun cellRefToColIndex(ref: String): Int {
        var col = 0
        for (ch in ref) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
            } else {
                break
            }
        }
        return (col - 1).coerceAtLeast(0)
    }

    /**
     * Generates a clean, valid MS Excel (.xlsx) workbook bytes for export or template download.
     */
    fun buildXlsxBytes(summaries: List<StudentLedgerSummary>, isTemplate: Boolean = false): ByteArray {
        val rowsData = mutableListOf<List<String>>()
        if (isTemplate) {
            rowsData.add(templateHeaders)
            rowsData.add(listOf("Aarav Sharma", "Rajesh Sharma", "9876543210", "Class 5", "A", "1", "REGULAR", "2200", "2200", "0"))
            rowsData.add(listOf("Priya Kumari", "Sunil Kumar", "9811223344", "Class 5", "A", "2", "REGULAR", "2200", "0", "2200"))
        } else {
            rowsData.add(
                listOf(
                    "Student Name", "Parent Name", "Mobile Number", "Class", "Section",
                    "Roll Number", "Payer Type", "Monthly Fee", "Month Expected",
                    "Month Paid", "Total Due", "Months Pending", "Red List Alert"
                )
            )
            summaries.forEach { s ->
                val st = s.student
                rowsData.add(
                    listOf(
                        st.name, st.parentName, st.mobileNumber, st.className, st.section,
                        st.rollNumber, st.payerType, st.monthlyFee.toInt().toString(),
                        s.selectedMonthExpected.toInt().toString(),
                        s.selectedMonthPaid.toInt().toString(),
                        s.totalDue.toInt().toString(),
                        s.monthsPending.toString(),
                        if (st.redListSelected) "YES" else "NO"
                    )
                )
            }
        }

        val sheetXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
            rowsData.forEachIndexed { rIdx, row ->
                val rNum = rIdx + 1
                append("""<row r="$rNum">""")
                row.forEachIndexed { cIdx, value ->
                    val ref = "${colIndexToLetter(cIdx)}$rNum"
                    val isNumeric = rIdx > 0 && value.matches(Regex("""^\d+(\.\d+)?$""")) && value.length <= 9
                    if (isNumeric) {
                        append("""<c r="$ref"><v>$value</v></c>""")
                    } else {
                        append("""<c r="$ref" t="inlineStr"><is><t>${escapeXml(value)}</t></is></c>""")
                    }
                }
                append("</row>")
            }
            append("</sheetData></worksheet>")
        }

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            fun addEntry(path: String, content: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            addEntry(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""
            )
            addEntry(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )
            addEntry(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets><sheet name="FeeLedger" sheetId="1" r:id="rId1"/></sheets>
</workbook>"""
            )
            addEntry(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>"""
            )
            addEntry("xl/worksheets/sheet1.xml", sheetXml)
        }
        return baos.toByteArray()
    }

    private fun colIndexToLetter(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A' + (n % 26)))
            n = (n / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun escapeXml(s: String): String =
        s.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}

/**
 * Fetches a Google Sheet directly from a pasted Google Sheets URL (strictly restricted to docs.google.com).
 */
object GoogleSheetUrlHelper {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val sheetIdRegex = Regex("""https://docs\.google\.com/spreadsheets/d/([a-zA-Z0-9_-]+)""")
    private val gidRegex = Regex("""[#?&]gid=(\d+)""")

    fun buildCsvExportUrl(sheetUrl: String): Result<String> {
        val trimmed = sheetUrl.trim()
        val match = sheetIdRegex.find(trimmed)
            ?: return Result.failure(
                IllegalArgumentException("Paste a valid Google Sheet link starting with https://docs.google.com/spreadsheets/d/...")
            )
        val sheetId = match.groupValues[1]
        val gid = gidRegex.find(trimmed)?.groupValues?.get(1) ?: "0"
        return Result.success("https://docs.google.com/spreadsheets/d/$sheetId/export?format=csv&gid=$gid")
    }

    suspend fun fetchRawSheet(sheetUrl: String): Result<RawSheetData> = withContext(Dispatchers.IO) {
        val exportUrl = buildCsvExportUrl(sheetUrl).getOrElse { return@withContext Result.failure(it) }
        try {
            val request = Request.Builder()
                .url(exportUrl)
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            "Could not read sheet (HTTP ${response.code}). Set sheet sharing to 'Anyone with the link can view' or use Apps Script Sync."
                        )
                    )
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank() || body.trimStart().startsWith("<!DOCTYPE", ignoreCase = true) || body.trimStart().startsWith("<html", ignoreCase = true)) {
                    return@withContext Result.failure(
                        IllegalStateException("Google Sheet requires login. Make it 'Anyone with the link → Viewer' OR connect via Apps Script Web App URL.")
                    )
                }
                val table = CsvHelper.parseRawTable(body, "Google Sheet")
                if (table.rows.isEmpty()) {
                    return@withContext Result.failure(IllegalArgumentException("Google Sheet has no data rows"))
                }
                Result.success(table)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
