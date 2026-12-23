package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClassSectionEntity
import com.example.data.Formatters
import com.example.data.MonthlyDashboardStats
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MoneyText
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalLedgerPalette

private data class ClassSectionViewItem(
    val key: String,
    val entity: ClassSectionEntity?,
    val className: String,
    val section: String,
    val defaultFee: Double,
    val teacher: String,
    val studentCount: Int,
    val expectedAmount: Double,
    val paidAmount: Double,
    val overdueCount: Int
)

@Composable
fun ClassesScreen(
    stats: MonthlyDashboardStats,
    classSections: List<ClassSectionEntity>,
    onAddClassSection: (className: String, section: String, defaultFee: Double, teacher: String) -> Unit,
    onUpdateClassSection: (entity: ClassSectionEntity, applyFeeToExistingStudents: Boolean) -> Unit = { _, _ -> },
    onDeleteClassSection: (id: Long, alsoDeleteStudents: Boolean) -> Unit,
    onSeedPreset: (String) -> Unit,
    onOpenDataHub: () -> Unit,
    onBulkAddStudents: (className: String, section: String, defaultFee: Double, nextRoll: Int) -> Unit,
    onAddSingleStudent: (className: String, section: String, defaultFee: Double) -> Unit,
    onAddFeeForClass: (String) -> Unit,
    onOpenLedgerForClass: (String) -> Unit,
    onExportClass: (String) -> Unit
) {
    val palette = LocalLedgerPalette.current
    var showAddClassDialog by remember { mutableStateOf(false) }
    var editingSection by remember { mutableStateOf<ClassSectionEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<ClassSectionViewItem?>(null) }

    // Merge defined ClassSectionEntity records with any class-sections discovered from students
    val mergedItems = remember(classSections, stats.allSummaries) {
        val byKey = linkedMapOf<String, ClassSectionViewItem>()
        classSections.forEach { cs ->
            val k = "${cs.className.lowercase()}|${cs.section.uppercase()}"
            byKey[k] = ClassSectionViewItem(
                key = k,
                entity = cs,
                className = cs.className,
                section = cs.section.uppercase(),
                defaultFee = cs.defaultMonthlyFee,
                teacher = cs.classTeacher,
                studentCount = 0,
                expectedAmount = 0.0,
                paidAmount = 0.0,
                overdueCount = 0
            )
        }
        stats.allSummaries.groupBy { "${it.student.className.lowercase()}|${it.student.section.uppercase()}" }
            .forEach { (k, students) ->
                val sample = students.first().student
                val existing = byKey[k]
                val expected = students.sumOf { it.selectedMonthExpected }
                val paid = students.sumOf { it.selectedMonthPaid }
                val overdue = students.count { it.isCriticalOverdue }
                byKey[k] = ClassSectionViewItem(
                    key = k,
                    entity = existing?.entity,
                    className = existing?.className ?: sample.className,
                    section = existing?.section ?: sample.section.uppercase(),
                    defaultFee = existing?.defaultFee ?: sample.monthlyFee,
                    teacher = existing?.teacher.orEmpty(),
                    studentCount = students.size,
                    expectedAmount = expected,
                    paidAmount = paid,
                    overdueCount = overdue
                )
            }
        byKey.values.sortedWith(compareBy({ classSortOrder(it.className) }, { it.className }, { it.section }))
    }

    if (showAddClassDialog) {
        AddClassSectionDialog(
            onDismiss = { showAddClassDialog = false },
            onConfirm = { cls, sec, fee, teacher ->
                onAddClassSection(cls, sec, fee, teacher)
                showAddClassDialog = false
            }
        )
    }

    editingSection?.let { target ->
        EditClassSectionDialog(
            entity = target,
            onDismiss = { editingSection = null },
            onConfirm = { updated, applyToExisting ->
                onUpdateClassSection(updated, applyToExisting)
                editingSection = null
            }
        )
    }

    deleteCandidate?.let { item ->
        val target = item.entity ?: return@let
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Remove ${target.className}-${target.section}?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (item.studentCount > 0) {
                        Text(
                            "This section currently has ${item.studentCount} student(s). Choose whether to remove only the section card or also permanently delete all its students and fee records."
                        )
                        Button(
                            onClick = {
                                onDeleteClassSection(target.id, true)
                                deleteCandidate = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.critical.accent),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("confirm_delete_class_with_students_btn")
                        ) {
                            Text("Remove Section & ${item.studentCount} Students")
                        }
                        OutlinedButton(
                            onClick = {
                                onDeleteClassSection(target.id, false)
                                deleteCandidate = null
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("confirm_delete_class_only_btn")
                        ) {
                            Text("Keep Students, Remove Card Only")
                        }
                    } else {
                        Text("This removes the empty class-section ${target.className}-${target.section}.")
                    }
                }
            },
            confirmButton = {
                if (item.studentCount == 0) {
                    Button(
                        onClick = {
                            onDeleteClassSection(target.id, false)
                            deleteCandidate = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.critical.accent),
                        modifier = Modifier.testTag("confirm_delete_class_btn")
                    ) { Text("Remove") }
                }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } }
        )
    }

    val cardAccents = listOf(
        palette.expected.accent to palette.expected.container,
        palette.teal to palette.received.container,
        palette.violet to palette.expected.container,
        palette.delayed.accent to palette.delayed.container,
        palette.critical.accent to palette.critical.container
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Header Panel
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
                    Text("Classes & Sections", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${mergedItems.size} section(s) • ${stats.allSummaries.size} total students",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText
                    )
                }
                Button(
                    onClick = { showAddClassDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.teal, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp).testTag("classes_add_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Class", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            // Easy Import Banner for schools WITH existing Excel/Google Sheet data
            Surface(
                onClick = onOpenDataHub,
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(palette.expected.gradStart, palette.teal)
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .testTag("classes_open_datahub_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Already have Excel / Google Sheet?",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            "Tap here to import .xlsx / CSV / Google Sheet in 1 minute",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            // Quick Class Presets Strip (for schools starting from scratch)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.violet, modifier = Modifier.size(15.dp))
                    Text(
                        "Quick Setup (No Excel? Add classes in 1 tap):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.mutedText
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PresetPill("Nursery–UKG") { onSeedPreset("PRE_PRIMARY") }
                    PresetPill("Class 1–5") { onSeedPreset("PRIMARY") }
                    PresetPill("Class 6–8") { onSeedPreset("MIDDLE") }
                    PresetPill("Class 9–12") { onSeedPreset("SENIOR") }
                    PresetPill("All (Nur–10)") { onSeedPreset("ALL") }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (mergedItems.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.Class,
                title = "No Classes Yet",
                subtitle = "Tap any Quick Setup preset above, add a custom Class-Section, or import your Excel / Google Sheet."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(mergedItems, key = { _, item -> item.key }) { idx, item ->
                    val (accent, container) = cardAccents[idx % cardAccents.size]
                    val pct = if (item.expectedAmount > 0.0) {
                        (item.paidAmount / item.expectedAmount).toFloat().coerceIn(0f, 1f)
                    } else 0f

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth().testTag("class_section_card_${item.key}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = item.section.take(2),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "${item.className} - Sec ${item.section}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (item.overdueCount > 0) {
                                            StatusPill(
                                                label = "${item.overdueCount} Red",
                                                accent = palette.critical.accent,
                                                container = palette.critical.container
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${item.studentCount} student(s) • Default ${Formatters.inr(item.defaultFee)}/mo" +
                                            if (item.teacher.isNotBlank()) " • ${item.teacher}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (item.entity != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { editingSection = item.entity },
                                            modifier = Modifier.testTag("edit_class_btn_${item.key}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.Edit,
                                                contentDescription = "Edit class section",
                                                tint = accent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { deleteCandidate = item },
                                            modifier = Modifier.testTag("delete_class_btn_${item.key}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete class section",
                                                tint = palette.mutedText,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (item.studentCount > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("Expected", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                                        MoneyText(item.expectedAmount, color = accent, fontSize = 14.sp)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Collected", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                                        MoneyText(item.paidAmount, color = palette.received.accent, fontSize = 14.sp)
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { pct },
                                    color = palette.received.accent,
                                    trackColor = container,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                            } else {
                                Surface(
                                    color = container.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Ready! Tap 'Bulk Add' below to add students in ${item.className}-${item.section} quickly.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }

                            // Action Row
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onBulkAddStudents(item.className, item.section, item.defaultFee, item.studentCount + 1) },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Bulk Add", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onAddSingleStudent(item.className, item.section, item.defaultFee) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("+1 Student", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { onAddFeeForClass(item.className) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Fee/Fine", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { onOpenLedgerForClass(item.className) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Ledger", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { onExportClass(item.className) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Export", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetPill(label: String, onClick: () -> Unit) {
    val palette = LocalLedgerPalette.current
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, palette.violet.copy(alpha = 0.5f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.violet),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        modifier = Modifier.height(48.dp)
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(3.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun AddClassSectionDialog(
    onDismiss: () -> Unit,
    onConfirm: (className: String, section: String, defaultFee: Double, teacher: String) -> Unit
) {
    var className by remember { mutableStateOf("") }
    var section by remember { mutableStateOf("A") }
    var feeText by remember { mutableStateOf("2000") }
    var teacher by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Class & Section", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Set up a dedicated space for students of this class and section.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalLedgerPalette.current.mutedText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = className,
                        onValueChange = { className = it },
                        label = { Text("Class Name *") },
                        placeholder = { Text("Class 5 / UKG") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f).testTag("new_class_name_input")
                    )
                    OutlinedTextField(
                        value = section,
                        onValueChange = { section = it.uppercase().take(3) },
                        label = { Text("Section") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f).testTag("new_class_section_input")
                    )
                }
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Default Monthly Fee (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_class_fee_input")
                )
                OutlinedTextField(
                    value = teacher,
                    onValueChange = { teacher = it },
                    label = { Text("Class Teacher (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        className.trim(),
                        section.trim().ifBlank { "A" },
                        feeText.toDoubleOrNull() ?: 2000.0,
                        teacher.trim()
                    )
                },
                enabled = className.isNotBlank() && (feeText.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.testTag("confirm_new_class_btn")
            ) {
                Text("Create")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EditClassSectionDialog(
    entity: ClassSectionEntity,
    onDismiss: () -> Unit,
    onConfirm: (updated: ClassSectionEntity, applyFeeToExistingStudents: Boolean) -> Unit
) {
    var className by remember(entity.id) { mutableStateOf(entity.className) }
    var section by remember(entity.id) { mutableStateOf(entity.section) }
    var feeText by remember(entity.id) { mutableStateOf(entity.defaultMonthlyFee.toInt().toString()) }
    var teacher by remember(entity.id) { mutableStateOf(entity.classTeacher) }
    var applyFeeToExisting by remember(entity.id) { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Class & Fee", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = className,
                        onValueChange = { className = it },
                        label = { Text("Class Name *") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f).testTag("edit_class_name_input")
                    )
                    OutlinedTextField(
                        value = section,
                        onValueChange = { section = it.uppercase().take(3) },
                        label = { Text("Section") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f).testTag("edit_class_section_input")
                    )
                }
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Default Monthly Fee (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_class_fee_input")
                )
                OutlinedTextField(
                    value = teacher,
                    onValueChange = { teacher = it },
                    label = { Text("Class Teacher (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Apply new fee to existing students", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("Updates monthly fee rate for students in this section", style = MaterialTheme.typography.labelSmall, color = LocalLedgerPalette.current.mutedText)
                    }
                    Switch(
                        checked = applyFeeToExisting,
                        onCheckedChange = { applyFeeToExisting = it },
                        modifier = Modifier.testTag("edit_class_apply_fee_switch")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updated = entity.copy(
                        className = className.trim(),
                        section = section.trim().ifBlank { "A" }.uppercase(),
                        defaultMonthlyFee = feeText.toDoubleOrNull() ?: entity.defaultMonthlyFee,
                        classTeacher = teacher.trim()
                    )
                    onConfirm(updated, applyFeeToExisting)
                },
                enabled = className.isNotBlank() && (feeText.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.testTag("confirm_edit_class_btn")
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun classSortOrder(name: String): Int {
    val l = name.trim().lowercase()
    return when {
        l.contains("play") -> 0
        l.contains("nursery") -> 1
        l.contains("lkg") -> 2
        l.contains("ukg") || l.contains("kg") || l.contains("prep") -> 3
        else -> {
            val digits = Regex("""\d+""").find(l)?.value?.toIntOrNull()
            if (digits != null) 10 + digits else 100
        }
    }
}
