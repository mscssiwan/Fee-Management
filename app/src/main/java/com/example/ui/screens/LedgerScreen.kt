package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BucketCategory
import com.example.data.Formatters
import com.example.data.MonthlyDashboardStats
import com.example.data.StudentEntity
import com.example.data.StudentLedgerSummary
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MoneyText
import com.example.ui.components.StatusPill
import com.example.ui.components.WhatsAppActionButton
import com.example.ui.components.openWhatsAppReminder
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalLedgerPalette

@Composable
fun LedgerScreen(
    stats: MonthlyDashboardStats,
    schoolName: String,
    countryCode: String,
    searchQuery: String,
    classFilter: String,
    bucketFilter: BucketCategory,
    isWideScreen: Boolean,
    onSearchChange: (String) -> Unit,
    onClassFilterChange: (String) -> Unit,
    onBucketFilterChange: (BucketCategory) -> Unit,
    onStudentClick: (Long) -> Unit,
    onRecordPayment: (Long) -> Unit,
    onAddFee: (Long?, String?) -> Unit,
    onAddStudent: () -> Unit,
    onExportCsv: (String) -> Unit,
    onImportCsv: () -> Unit,
    onOpenDataHub: () -> Unit = onImportCsv,
    onToastMessage: (String) -> Unit,
    onEditStudent: (StudentEntity) -> Unit = {},
    onDeleteStudent: (StudentEntity) -> Unit = {}
) {
    val context = LocalContext.current
    val palette = LocalLedgerPalette.current

    val filtered = remember(stats.allSummaries, searchQuery, classFilter, bucketFilter) {
        stats.allSummaries.filter { s ->
            val st = s.student
            val matchQuery = s.matchesSearch(searchQuery)
            val matchClass = classFilter == "All" || st.className == classFilter
            val matchBucket = when (bucketFilter) {
                BucketCategory.ALL -> true
                BucketCategory.RECEIVED -> s.isPaidThisMonth
                BucketCategory.DELAYED_REGULAR -> s.isDelayedRegular
                BucketCategory.CRITICAL_OVERDUE -> s.isCriticalOverdue
            }
            matchQuery && matchClass && matchBucket
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Controls Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Student Fee Ledger", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${filtered.size} of ${stats.allSummaries.size} students • ${Formatters.monthLabel(stats.monthKey)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText
                    )
                }
                Button(
                    onClick = onAddStudent,
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = palette.teal,
                        contentColor = androidx.compose.ui.graphics.Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("add_student_btn")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Student", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search name, Adm No., father name, or mobile...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.teal) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchChange("") }, modifier = Modifier.testTag("ledger_search_clear_btn")) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ledger_search_input")
            )

            // Colorful Action pills: Record Fee / Import CSV / Export CSV
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onAddFee(null, if (classFilter == "All") null else classFilter) },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = palette.violet,
                        contentColor = androidx.compose.ui.graphics.Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("ledger_add_fee_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Fee / Fine")
                }
                OutlinedButton(
                    onClick = onOpenDataHub,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.expected.accent.copy(alpha = 0.55f)),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = palette.expected.accent),
                    modifier = Modifier.testTag("ledger_import_csv_btn")
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = stringResource(R.string.action_import_csv), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Excel / Sheet")
                }
                OutlinedButton(
                    onClick = { onExportCsv(classFilter) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.received.accent.copy(alpha = 0.45f)),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = palette.received.accent),
                    modifier = Modifier.testTag("ledger_export_csv_btn")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = stringResource(R.string.action_export_csv), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (classFilter == "All") "Export All CSV" else "Export $classFilter")
                }
            }

            // Status Bucket Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BucketCategory.entries.forEach { bucket ->
                    val label = when (bucket) {
                        BucketCategory.ALL -> "All"
                        BucketCategory.RECEIVED -> "Paid"
                        BucketCategory.DELAYED_REGULAR -> "Delayed"
                        BucketCategory.CRITICAL_OVERDUE -> "Red 2+ Mo"
                    }
                    FilterChip(
                        selected = bucketFilter == bucket,
                        onClick = { onBucketFilterChange(bucket) },
                        label = { Text(label) }
                    )
                }
                Spacer(Modifier.width(6.dp))
                (listOf("All") + stats.classes).forEach { cls ->
                    FilterChip(
                        selected = classFilter == cls,
                        onClick = { onClassFilterChange(cls) },
                        label = { Text(cls) }
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (stats.allSummaries.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.PersonAdd,
                title = "No Students Yet",
                subtitle = "Create class-wise sections in the Classes tab, tap 'Add Student' above, or import Excel / Google Sheet."
            )
        } else if (filtered.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.Search,
                title = "No matching students",
                subtitle = "Try searching by student name, admission number, father name, or mobile number."
            )
        } else if (isWideScreen) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Student & Adm/Roll", modifier = Modifier.weight(1.4f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Class", modifier = Modifier.weight(0.7f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Father / Mobile", modifier = Modifier.weight(1.25f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Paid (${Formatters.monthLabel(stats.monthKey)})", modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Total Due", modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Status", modifier = Modifier.weight(0.75f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Actions", modifier = Modifier.width(216.dp), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(filtered, key = { it.student.id }) { s ->
                        LedgerTableRow(
                            summary = s,
                            onClick = { onStudentClick(s.student.id) },
                            onPay = { onRecordPayment(s.student.id) },
                            onAddFee = { onAddFee(s.student.id, null) },
                            onEdit = { onEditStudent(s.student) },
                            onDelete = { onDeleteStudent(s.student) },
                            onWhatsApp = {
                                openWhatsAppReminder(context, s, schoolName, countryCode, stats.monthKey, onToastMessage)
                            }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.student.id }) { s ->
                    LedgerMobileCard(
                        summary = s,
                        monthKey = stats.monthKey,
                        onClick = { onStudentClick(s.student.id) },
                        onPay = { onRecordPayment(s.student.id) },
                        onAddFee = { onAddFee(s.student.id, null) },
                        onEdit = { onEditStudent(s.student) },
                        onDelete = { onDeleteStudent(s.student) },
                        onWhatsApp = {
                            openWhatsAppReminder(context, s, schoolName, countryCode, stats.monthKey, onToastMessage)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LedgerMobileCard(
    summary: StudentLedgerSummary,
    monthKey: String,
    onClick: () -> Unit,
    onPay: () -> Unit,
    onAddFee: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onWhatsApp: () -> Unit
) {
    val palette = LocalLedgerPalette.current
    val st = summary.student
    val (colors, badge) = when {
        summary.isCriticalOverdue -> palette.critical to "${summary.monthsPending}M RED"
        summary.isDelayedRegular -> palette.delayed to "DELAYED"
        else -> palette.received to "PAID"
    }
    val metaLine = buildString {
        append("${st.className}-${st.section}")
        if (st.admissionNumber.isNotBlank()) append(" • Adm ${st.admissionNumber}")
        if (st.rollNumber.isNotBlank()) append(" • Roll ${st.rollNumber}")
    }

    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ledger_card_${st.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(st.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        metaLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Father: ${st.parentName}${if (st.mobileNumber.isNotBlank()) " • ${st.mobileNumber}" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(badge, colors.accent, colors.container)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column {
                        Text("Paid (${Formatters.monthLabel(monthKey)})", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                        MoneyText(summary.selectedMonthPaid, color = palette.received.accent, fontSize = 14.sp)
                    }
                    Column {
                        Text("Total Due", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                        MoneyText(
                            summary.totalDue,
                            color = if (summary.totalDue > 0) colors.accent else palette.received.accent,
                            fontSize = 14.sp
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("ledger_edit_${st.id}")) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit student", tint = palette.expected.accent, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("ledger_delete_${st.id}")) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove student", tint = palette.critical.accent, modifier = Modifier.size(19.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onAddFee,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.height(48.dp).testTag("ledger_add_fee_${st.id}")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Fee", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = onPay,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.height(48.dp).testTag("ledger_pay_${st.id}")
                ) {
                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pay", style = MaterialTheme.typography.labelLarge)
                }
                if (summary.totalDue > 0) {
                    WhatsAppActionButton(onClick = onWhatsApp, testTag = "ledger_wa_${st.id}")
                }
            }
        }
    }
}

@Composable
private fun LedgerTableRow(
    summary: StudentLedgerSummary,
    onClick: () -> Unit,
    onPay: () -> Unit,
    onAddFee: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onWhatsApp: () -> Unit
) {
    val palette = LocalLedgerPalette.current
    val st = summary.student
    val (colors, badge) = when {
        summary.isCriticalOverdue -> palette.critical to "${summary.monthsPending}M RED"
        summary.isDelayedRegular -> palette.delayed to "DELAYED"
        else -> palette.received to "PAID"
    }
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1.4f)) {
                Text(st.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val sub = buildString {
                    if (st.admissionNumber.isNotBlank()) append("Adm ${st.admissionNumber} • ")
                    append("Roll #${st.rollNumber} • ${st.payerType}")
                }
                Text(sub, style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
            }
            Text("${st.className}-${st.section}", modifier = Modifier.weight(0.7f), style = MaterialTheme.typography.bodySmall)
            Column(modifier = Modifier.weight(1.25f)) {
                Text(st.parentName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("+${st.countryCode} ${st.mobileNumber}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMono, color = palette.mutedText)
            }
            MoneyText(summary.selectedMonthPaid, color = palette.received.accent, fontSize = 13.sp, modifier = Modifier.weight(0.8f))
            MoneyText(summary.totalDue, color = if (summary.totalDue > 0) colors.accent else palette.received.accent, fontSize = 13.sp, modifier = Modifier.weight(0.8f))
            Box(modifier = Modifier.weight(0.75f)) {
                StatusPill(badge, colors.accent, colors.container)
            }
            Row(modifier = Modifier.width(216.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit student", tint = palette.expected.accent, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onAddFee) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add fee", tint = palette.violet, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove student", tint = palette.critical.accent, modifier = Modifier.size(18.dp))
                }
                if (summary.totalDue > 0) {
                    WhatsAppActionButton(onClick = onWhatsApp)
                }
                OutlinedButton(
                    onClick = onPay,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Pay", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun Box(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Box(modifier = modifier) { content() }
}
