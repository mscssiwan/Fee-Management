package com.example.data

import kotlin.math.max

data class CsvImportRow(
    val name: String,
    val parentName: String,
    val mobileNumber: String,
    val className: String,
    val section: String,
    val rollNumber: String,
    val payerType: String,
    val monthlyFee: Double,
    val paidAmount: Double,
    val extraDue: Double
)

data class CsvImportResult(
    val validRows: List<CsvImportRow>,
    val skippedRows: Int,
    val errors: List<String>
)

object CsvHelper {
    private val headerCols = listOf(
        "Student Name",
        "Parent Name",
        "Mobile Number",
        "Class",
        "Section",
        "Roll Number",
        "Payer Type",
        "Monthly Fee",
        "Month Expected",
        "Month Paid",
        "Total Due",
        "Months Pending",
        "Red List Alert Included"
    )

    fun exportToCsv(summaries: List<StudentLedgerSummary>): String {
        val sb = StringBuilder()
        // UTF-8 BOM so Excel opens Indian characters cleanly
        sb.append('\uFEFF')
        sb.append(headerCols.joinToString(",") { escapeCsv(it) })
        sb.append("\r\n")

        summaries.forEach { s ->
            val st = s.student
            val row = listOf(
                st.name,
                st.parentName,
                st.mobileNumber,
                st.className,
                st.section,
                st.rollNumber,
                st.payerType,
                st.monthlyFee.toInt().toString(),
                s.selectedMonthExpected.toInt().toString(),
                s.selectedMonthPaid.toInt().toString(),
                s.totalDue.toInt().toString(),
                s.monthsPending.toString(),
                if (st.redListSelected) "YES" else "NO"
            )
            sb.append(row.joinToString(",") { escapeCsv(it) })
            sb.append("\r\n")
        }
        return sb.toString()
    }

    fun parseCsv(rawContent: String): CsvImportResult {
        val cleaned = rawContent.removePrefix("\uFEFF")
        val lines = cleaned.split(Regex("""\r?\n""")).filter { it.isNotBlank() }
        if (lines.isEmpty()) {
            return CsvImportResult(emptyList(), 0, listOf("CSV file is empty"))
        }

        val rows = lines.map { parseCsvLine(it) }
        val firstRowLower = rows.first().map { it.trim().lowercase() }
        val hasHeader = firstRowLower.any {
            it.contains("name") || it.contains("student") || it.contains("class") || it.contains("roll")
        }

        val dataRows = if (hasHeader) rows.drop(1) else rows
        val valid = mutableListOf<CsvImportRow>()
        val errors = mutableListOf<String>()
        var skipped = 0

        // Detect column indices if header is present
        val nameIdx = findCol(firstRowLower, listOf("student name", "student", "name"), 0, hasHeader)
        val parentIdx = findCol(firstRowLower, listOf("parent name", "parent", "father", "guardian"), 1, hasHeader)
        val mobileIdx = findCol(firstRowLower, listOf("mobile", "phone", "contact"), 2, hasHeader)
        val classIdx = findCol(firstRowLower, listOf("class", "grade", "std"), 3, hasHeader)
        val secIdx = findCol(firstRowLower, listOf("section", "sec"), 4, hasHeader)
        val rollIdx = findCol(firstRowLower, listOf("roll"), 5, hasHeader)
        val payerIdx = findCol(firstRowLower, listOf("payer type", "type", "payer"), 6, hasHeader)
        val feeIdx = findCol(firstRowLower, listOf("monthly fee", "fee", "tuition"), 7, hasHeader)
        val paidIdx = findCol(firstRowLower, listOf("month paid", "paid"), 9, hasHeader)
        val dueIdx = findCol(firstRowLower, listOf("total due", "due", "pending"), 10, hasHeader)

        dataRows.forEachIndexed { idx, cols ->
            val name = cols.getOrNull(nameIdx)?.trim().orEmpty()
            val className = cols.getOrNull(classIdx)?.trim().orEmpty()
            if (name.isBlank() || className.isBlank()) {
                skipped++
                if (errors.size < 5) {
                    errors += "Row ${idx + if (hasHeader) 2 else 1}: Missing student name or class"
                }
                return@forEachIndexed
            }

            val parentName = cols.getOrNull(parentIdx)?.trim().orEmpty().ifBlank { "Parent of $name" }
            val mobile = cols.getOrNull(mobileIdx)?.filter { it.isDigit() }.orEmpty().takeLast(10)
            val section = cols.getOrNull(secIdx)?.trim().orEmpty().ifBlank { "A" }.uppercase()
            val roll = cols.getOrNull(rollIdx)?.trim().orEmpty().ifBlank { "${idx + 1}" }
            val payerRaw = cols.getOrNull(payerIdx)?.trim().orEmpty().uppercase()
            val payerType = if (payerRaw.contains("IRREG")) "IRREGULAR" else "REGULAR"
            val monthlyFee = parseAmount(cols.getOrNull(feeIdx)).let { if (it <= 0.0) 2000.0 else it }
            val paid = max(0.0, parseAmount(cols.getOrNull(paidIdx)))
            val due = max(0.0, parseAmount(cols.getOrNull(dueIdx)))

            valid += CsvImportRow(
                name = name,
                parentName = parentName,
                mobileNumber = mobile.ifBlank { "9800000000" },
                className = if (className.startsWith("Class", ignoreCase = true)) className else "Class $className",
                section = section,
                rollNumber = roll,
                payerType = payerType,
                monthlyFee = monthlyFee,
                paidAmount = paid,
                extraDue = due
            )
        }

        return CsvImportResult(valid, skipped, errors)
    }

    private fun findCol(headers: List<String>, keywords: List<String>, fallback: Int, hasHeader: Boolean): Int {
        if (!hasHeader) return fallback
        for (keyword in keywords) {
            val idx = headers.indexOfFirst { it.contains(keyword) }
            if (idx >= 0) return idx
        }
        return fallback
    }

    private fun parseAmount(raw: String?): Double {
        if (raw.isNullOrBlank()) return 0.0
        val clean = raw.replace("₹", "").replace(",", "").replace("INR", "", ignoreCase = true).trim()
        return clean.toDoubleOrNull() ?: 0.0
    }

    private fun escapeCsv(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuote) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    fun parseRawTable(rawContent: String, sourceLabel: String = "CSV File"): RawSheetData {
        val cleaned = rawContent.removePrefix("\uFEFF")
        val lines = cleaned.split(Regex("""\r?\n""")).filter { it.isNotBlank() }
        if (lines.isEmpty()) {
            return RawSheetData(sourceLabel, emptyList(), emptyList())
        }
        val parsed = lines.map { parseCsvLine(it) }
        val maxCols = parsed.maxOfOrNull { it.size } ?: 0
        val padded = parsed.map { row ->
            if (row.size < maxCols) row + List(maxCols - row.size) { "" } else row
        }
        val firstRow = padded.first()
        val hasHeader = firstRow.any { cell ->
            val l = cell.trim().lowercase()
            l.contains("name") || l.contains("student") || l.contains("class") ||
                l.contains("roll") || l.contains("mobile") || l.contains("fee") || l.contains("parent")
        }
        val headers = if (hasHeader) {
            firstRow.mapIndexed { idx, h -> h.trim().ifBlank { "Column ${idx + 1}" } }
        } else {
            List(maxCols) { idx -> "Column ${idx + 1}" }
        }
        val dataRows = if (hasHeader) padded.drop(1) else padded
        return RawSheetData(sourceLabel, headers, dataRows)
    }

    fun applyColumnMapping(
        raw: RawSheetData,
        mapping: ColumnMapping,
        defaultClass: String = "Class 1",
        defaultSection: String = "A",
        defaultFee: Double = 2000.0
    ): CsvImportResult {
        val valid = mutableListOf<CsvImportRow>()
        val errors = mutableListOf<String>()
        var skipped = 0

        raw.rows.forEachIndexed { idx, cols ->
            val name = if (mapping.nameCol >= 0) cols.getOrNull(mapping.nameCol)?.trim().orEmpty() else ""
            if (name.isBlank()) {
                skipped++
                if (errors.size < 5) {
                    errors += "Row ${idx + 2}: Missing student name"
                }
                return@forEachIndexed
            }

            val rawClass = if (mapping.classCol >= 0) cols.getOrNull(mapping.classCol)?.trim().orEmpty() else ""
            val resolvedClass = rawClass.ifBlank { defaultClass.ifBlank { "Class 1" } }
            val normalizedClass = normalizeClassName(resolvedClass)

            val rawSec = if (mapping.sectionCol >= 0) cols.getOrNull(mapping.sectionCol)?.trim().orEmpty() else ""
            val section = rawSec.ifBlank { defaultSection.ifBlank { "A" } }.uppercase()

            val roll = (if (mapping.rollCol >= 0) cols.getOrNull(mapping.rollCol)?.trim().orEmpty() else "")
                .ifBlank { "${idx + 1}" }

            val parentName = (if (mapping.parentCol >= 0) cols.getOrNull(mapping.parentCol)?.trim().orEmpty() else "")
                .ifBlank { "Parent of $name" }

            val mobile = (if (mapping.mobileCol >= 0) cols.getOrNull(mapping.mobileCol)?.filter { it.isDigit() }.orEmpty().takeLast(10) else "")
                .ifBlank { "9800000000" }

            val payerRaw = (if (mapping.payerTypeCol >= 0) cols.getOrNull(mapping.payerTypeCol)?.trim().orEmpty().uppercase() else "")
            val payerType = if (payerRaw.contains("IRREG")) "IRREGULAR" else "REGULAR"

            val feeParsed = if (mapping.feeCol >= 0) parseAmount(cols.getOrNull(mapping.feeCol)) else 0.0
            val monthlyFee = if (feeParsed > 0.0) feeParsed else defaultFee.coerceAtLeast(100.0)

            val paid = max(0.0, if (mapping.paidCol >= 0) parseAmount(cols.getOrNull(mapping.paidCol)) else 0.0)
            val due = max(0.0, if (mapping.dueCol >= 0) parseAmount(cols.getOrNull(mapping.dueCol)) else 0.0)

            valid += CsvImportRow(
                name = name,
                parentName = parentName,
                mobileNumber = mobile,
                className = normalizedClass,
                section = section,
                rollNumber = roll,
                payerType = payerType,
                monthlyFee = monthlyFee,
                paidAmount = paid,
                extraDue = due
            )
        }
        return CsvImportResult(valid, skipped, errors)
    }

    private fun normalizeClassName(raw: String): String {
        val trimmed = raw.trim()
        val lower = trimmed.lowercase()
        return when {
            lower.startsWith("class") || lower.startsWith("nursery") ||
                lower.startsWith("lkg") || lower.startsWith("ukg") ||
                lower.startsWith("kg") || lower.startsWith("play") ||
                lower.startsWith("prep") || lower.startsWith("pre-") -> trimmed
            else -> "Class $trimmed"
        }
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                c == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(c)
            }
            i++
        }
        result.add(current.toString())
        return result
    }
}
