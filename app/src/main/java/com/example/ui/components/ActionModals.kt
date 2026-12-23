package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppSettingsEntity
import com.example.data.FeeRecordEntity
import com.example.data.Formatters
import com.example.data.LogoStorageHelper
import com.example.data.SampleDataProvider
import com.example.data.StudentEntity
import com.example.data.StudentLedgerSummary
import com.example.ui.SendQueueState
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalLedgerPalette
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentDialog(
    students: List<StudentLedgerSummary>,
    preselectedStudentId: Long?,
    defaultMonth: String,
    onDismiss: () -> Unit,
    onConfirm: (studentId: Long, monthKey: String, amount: Double, mode: String, receiptNo: String, note: String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedStudent by remember {
        mutableStateOf(students.find { it.student.id == preselectedStudentId } ?: students.firstOrNull())
    }
    val matchingStudents = remember(students, searchQuery) {
        if (searchQuery.isBlank()) students else students.filter { it.matchesSearch(searchQuery) }
    }
    var selectedMonth by remember { mutableStateOf(defaultMonth) }
    var amountText by remember {
        mutableStateOf(
            selectedStudent?.let { s ->
                val suggestion = if (s.totalDue > 0) s.totalDue else s.student.monthlyFee
                suggestion.toInt().toString()
            } ?: ""
        )
    }
    var mode by remember { mutableStateOf("UPI") }
    var receiptNo by remember { mutableStateOf("RCP-${(System.currentTimeMillis() % 9000) + 1000}") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Fee Payment", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter by name, adm no., father, mobile...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("payment_student_search")
                )
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedStudent?.let {
                            val adm = if (it.student.admissionNumber.isNotBlank()) " • Adm ${it.student.admissionNumber}" else ""
                            "${it.student.name} (${it.student.className}-${it.student.section}$adm)"
                        } ?: "Select student",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Student (${matchingStudents.size})") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        if (matchingStudents.isEmpty()) {
                            DropdownMenuItem(text = { Text("No matching student found") }, onClick = { expanded = false })
                        } else {
                            matchingStudents.take(40).forEach { s ->
                                DropdownMenuItem(
                                    text = {
                                        val adm = if (s.student.admissionNumber.isNotBlank()) " • Adm ${s.student.admissionNumber}" else ""
                                        Text("${s.student.name}$adm • ${s.student.className}-${s.student.section} (Due ${Formatters.inr(s.totalDue)})")
                                    },
                                    onClick = {
                                        selectedStudent = s
                                        amountText = (if (s.totalDue > 0) s.totalDue else s.student.monthlyFee).toInt().toString()
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Quick fill buttons
                selectedStudent?.let { s ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (s.totalDue > 0) {
                            OutlinedButton(
                                onClick = { amountText = s.totalDue.toInt().toString() },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Full Due ${Formatters.inr(s.totalDue)}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        OutlinedButton(
                            onClick = { amountText = s.student.monthlyFee.toInt().toString() },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("1 Mo ${Formatters.inr(s.student.monthlyFee)}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("payment_amount_input")
                )

                Text("Payment Mode", style = MaterialTheme.typography.labelMedium, color = LocalLedgerPalette.current.mutedText)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("CASH", "UPI", "BANK", "CHEQUE").forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m) },
                            modifier = Modifier.testTag("mode_chip_$m")
                        )
                    }
                }

                Text("Applied Month", style = MaterialTheme.typography.labelMedium, color = LocalLedgerPalette.current.mutedText)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SampleDataProvider.availableMonths.forEach { mk ->
                        FilterChip(
                            selected = selectedMonth == mk,
                            onClick = { selectedMonth = mk },
                            label = { Text(Formatters.monthLabel(mk)) }
                        )
                    }
                }

                OutlinedTextField(
                    value = receiptNo,
                    onValueChange = { receiptNo = it },
                    label = { Text("Receipt No.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Reference / Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val st = selectedStudent ?: return@Button
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    onConfirm(st.student.id, selectedMonth, amt, mode, receiptNo, note)
                    onDismiss()
                },
                enabled = selectedStudent != null && (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.testTag("confirm_payment_btn")
            ) {
                Text("Save Payment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFeeOrFineDialog(
    students: List<StudentLedgerSummary>,
    classes: List<String>,
    preselectedStudentId: Long?,
    preselectedClass: String?,
    defaultMonth: String,
    onDismiss: () -> Unit,
    onConfirm: (targetStudentIds: List<Long>, monthKey: String, title: String, amount: Double, category: String, dueDate: String) -> Unit
) {
    var targetScope by remember {
        mutableStateOf(
            when {
                preselectedStudentId != null -> "STUDENT"
                preselectedClass != null -> "CLASS"
                else -> "STUDENT"
            }
        )
    }
    var selectedStudent by remember {
        mutableStateOf(students.find { it.student.id == preselectedStudentId } ?: students.firstOrNull())
    }
    var studentSearch by remember { mutableStateOf("") }
    val matchingStudents = remember(students, studentSearch) {
        if (studentSearch.isBlank()) students else students.filter { it.matchesSearch(studentSearch) }
    }
    var selectedClass by remember { mutableStateOf(preselectedClass ?: classes.firstOrNull() ?: "Class 1") }
    var studentMenuExpanded by remember { mutableStateOf(false) }
    var classMenuExpanded by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf("FINE") }
    var title by remember { mutableStateOf("Late Fee Fine") }
    var amountText by remember { mutableStateOf("200") }
    var selectedMonth by remember { mutableStateOf(defaultMonth) }
    var dueDate by remember { mutableStateOf("$defaultMonth-25") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Fee or Fine", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("STUDENT" to "1 Student", "CLASS" to "By Class", "ALL" to "All").forEach { (key, label) ->
                        FilterChip(
                            selected = targetScope == key,
                            onClick = { targetScope = key },
                            label = { Text(label) }
                        )
                    }
                }

                when (targetScope) {
                    "STUDENT" -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = studentSearch,
                            onValueChange = { studentSearch = it },
                            placeholder = { Text("Filter name, adm no., father, mobile...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        ExposedDropdownMenuBox(
                            expanded = studentMenuExpanded,
                            onExpandedChange = { studentMenuExpanded = !studentMenuExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedStudent?.let {
                                    val adm = if (it.student.admissionNumber.isNotBlank()) " • Adm ${it.student.admissionNumber}" else ""
                                    "${it.student.name} (${it.student.className}-${it.student.section}$adm)"
                                } ?: "Select student",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Target Student (${matchingStudents.size})") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = studentMenuExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(expanded = studentMenuExpanded, onDismissRequest = { studentMenuExpanded = false }) {
                                matchingStudents.take(40).forEach { s ->
                                    DropdownMenuItem(
                                        text = { Text("${s.student.name} (${s.student.className}-${s.student.section})") },
                                        onClick = { selectedStudent = s; studentMenuExpanded = false }
                                    )
                                }
                            }
                        }
                    }

                    "CLASS" -> ExposedDropdownMenuBox(
                        expanded = classMenuExpanded,
                        onExpandedChange = { classMenuExpanded = !classMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedClass,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Target Class") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classMenuExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = classMenuExpanded, onDismissRequest = { classMenuExpanded = false }) {
                            classes.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text(c) },
                                    onClick = { selectedClass = c; classMenuExpanded = false }
                                )
                            }
                        }
                    }

                    else -> Text(
                        "Applies to all ${students.size} active students",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalLedgerPalette.current.mutedText
                    )
                }

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("TUITION", "TRANSPORT", "EXAM", "FINE", "OTHER").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                title = when (cat) {
                                    "TUITION" -> "Monthly Tuition Fee"
                                    "TRANSPORT" -> "School Bus Transport"
                                    "EXAM" -> "Term Exam Fee"
                                    "FINE" -> "Late Fee Fine"
                                    else -> "Misc School Fee"
                                }
                            },
                            label = { Text(cat) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Fee / Fine Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_fee_amount_input")
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SampleDataProvider.availableMonths.forEach { mk ->
                        FilterChip(
                            selected = selectedMonth == mk,
                            onClick = {
                                selectedMonth = mk
                                dueDate = "$mk-20"
                            },
                            label = { Text(Formatters.monthLabel(mk)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("Due Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ids = when (targetScope) {
                        "STUDENT" -> listOfNotNull(selectedStudent?.student?.id)
                        "CLASS" -> students.filter { it.student.className == selectedClass }.map { it.student.id }
                        else -> students.map { it.student.id }
                    }
                    onConfirm(ids, selectedMonth, title, amountText.toDoubleOrNull() ?: 0.0, category, dueDate)
                    onDismiss()
                },
                enabled = title.isNotBlank() && (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.testTag("confirm_add_fee_btn")
            ) {
                Text("Add Charge")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddStudentDialog(
    preselectedClass: String = "Class 1",
    preselectedSection: String = "A",
    preselectedFee: Double = 2000.0,
    onDismiss: () -> Unit,
    onConfirm: (name: String, parent: String, mobile: String, className: String, section: String, roll: String, admissionNumber: String, payerType: String, fee: Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var admissionNumber by remember { mutableStateOf("") }
    var parent by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var className by remember(preselectedClass) { mutableStateOf(preselectedClass) }
    var section by remember(preselectedSection) { mutableStateOf(preselectedSection) }
    var roll by remember { mutableStateOf("") }
    var payerType by remember { mutableStateOf("REGULAR") }
    var feeText by remember(preselectedFee) { mutableStateOf(preselectedFee.toInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Student", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Student Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_student_name_input")
                )
                OutlinedTextField(
                    value = admissionNumber,
                    onValueChange = { admissionNumber = it.uppercase() },
                    label = { Text("Admission Number (optional)") },
                    placeholder = { Text("e.g. ADM-101") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_student_adm_input")
                )
                OutlinedTextField(
                    value = parent,
                    onValueChange = { parent = it },
                    label = { Text("Father / Guardian Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_student_parent_input")
                )
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it.filter { c -> c.isDigit() }.take(10) },
                    label = { Text("Mobile (10 digits)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_student_mobile_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.weight(1f).testTag("add_student_class_input"))
                    OutlinedTextField(value = section, onValueChange = { section = it.uppercase() }, label = { Text("Sec") }, singleLine = true, modifier = Modifier.weight(0.5f))
                    OutlinedTextField(value = roll, onValueChange = { roll = it }, label = { Text("Roll") }, singleLine = true, modifier = Modifier.weight(0.6f))
                }
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Monthly Tuition Fee (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_student_fee_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("REGULAR", "IRREGULAR").forEach { pt ->
                        FilterChip(
                            selected = payerType == pt,
                            onClick = { payerType = pt },
                            label = { Text(pt) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(name, parent, mobile, className, section, roll.ifBlank { "1" }, admissionNumber, payerType, feeText.toDoubleOrNull() ?: 2000.0)
                    onDismiss()
                },
                enabled = name.isNotBlank() && parent.isNotBlank() && (feeText.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.testTag("confirm_add_student_btn")
            ) {
                Text("Add Student")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun EditStudentDialog(
    student: StudentEntity,
    onDismiss: () -> Unit,
    onSave: (name: String, parent: String, mobile: String, className: String, section: String, roll: String, admissionNumber: String, payerType: String, fee: Double) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val palette = LocalLedgerPalette.current
    var name by remember(student.id) { mutableStateOf(student.name) }
    var admissionNumber by remember(student.id) { mutableStateOf(student.admissionNumber) }
    var parent by remember(student.id) { mutableStateOf(student.parentName) }
    var mobile by remember(student.id) { mutableStateOf(student.mobileNumber) }
    var className by remember(student.id) { mutableStateOf(student.className) }
    var section by remember(student.id) { mutableStateOf(student.section) }
    var roll by remember(student.id) { mutableStateOf(student.rollNumber) }
    var payerType by remember(student.id) { mutableStateOf(student.payerType) }
    var feeText by remember(student.id) { mutableStateOf(student.monthlyFee.toInt().toString()) }
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Remove ${student.name}?") },
            text = { Text("This permanently removes this student along with their fee charges and payment receipts.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.critical.accent)
                ) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Student Details", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Student Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("edit_student_name_input"))
                OutlinedTextField(value = admissionNumber, onValueChange = { admissionNumber = it.uppercase() }, label = { Text("Admission Number") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("edit_student_adm_input"))
                OutlinedTextField(value = parent, onValueChange = { parent = it }, label = { Text("Father / Guardian Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it.filter { c -> c.isDigit() }.take(10) },
                    label = { Text("Mobile (10 digits)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = section, onValueChange = { section = it.uppercase() }, label = { Text("Sec") }, singleLine = true, modifier = Modifier.weight(0.5f))
                    OutlinedTextField(value = roll, onValueChange = { roll = it }, label = { Text("Roll") }, singleLine = true, modifier = Modifier.weight(0.6f))
                }
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Monthly Tuition Fee (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_student_fee_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("REGULAR", "IRREGULAR").forEach { pt ->
                        FilterChip(
                            selected = payerType == pt,
                            onClick = { payerType = pt },
                            label = { Text(pt) }
                        )
                    }
                }
                if (onDelete != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.critical.accent),
                        border = BorderStroke(1.dp, palette.critical.border),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("edit_student_delete_btn")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Remove Student")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(name, parent, mobile, className, section, roll, admissionNumber, payerType, feeText.toDoubleOrNull() ?: student.monthlyFee)
                    onDismiss()
                },
                enabled = name.isNotBlank() && (feeText.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.testTag("confirm_edit_student_btn")
            ) { Text("Save Changes") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun EditFeeRecordDialog(
    fee: FeeRecordEntity,
    onDismiss: () -> Unit,
    onSave: (title: String, amount: Double, category: String, dueDate: String) -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalLedgerPalette.current
    var title by remember(fee.id) { mutableStateOf(fee.title) }
    var amountText by remember(fee.id) { mutableStateOf(fee.amount.toInt().toString()) }
    var category by remember(fee.id) { mutableStateOf(fee.category) }
    var dueDate by remember(fee.id) { mutableStateOf(fee.dueDate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Fee Charge", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Month: ${Formatters.monthLabel(fee.monthKey)}", style = MaterialTheme.typography.labelMedium, color = palette.mutedText)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Fee Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_fee_amount_input")
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("TUITION", "TRANSPORT", "EXAM", "FINE", "OTHER").forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.critical.accent),
                    border = BorderStroke(1.dp, palette.critical.border),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Remove This Fee Charge")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(title, amountText.toDoubleOrNull() ?: fee.amount, category, dueDate)
                    onDismiss()
                },
                enabled = title.isNotBlank() && (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.testTag("confirm_edit_fee_btn")
            ) { Text("Update Fee") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun WhatsAppSendQueueDialog(
    queueState: SendQueueState,
    allSummaries: List<StudentLedgerSummary>,
    schoolName: String,
    countryCode: String,
    selectedMonth: String,
    onOpenAndAdvance: () -> Unit,
    onSkip: () -> Unit,
    onClose: () -> Unit,
    onToastMessage: (String) -> Unit,
    preferredWhatsAppApp: String = AppSettingsEntity.WHATSAPP_AUTO,
    schoolWhatsAppNumber: String = "",
    reminderStartDay: Int = 5,
    reminderEndDay: Int = 10
) {
    val context = LocalContext.current
    val palette = LocalLedgerPalette.current
    val total = queueState.queueStudentIds.size
    val isFinished = queueState.currentIndex >= total
    val currentId = queueState.queueStudentIds.getOrNull(queueState.currentIndex)
    val currentSummary = allSummaries.find { it.student.id == currentId }
    val progress = if (total == 0) 1f else (queueState.currentIndex.toFloat() / total.toFloat()).coerceIn(0f, 1f)

    AlertDialog(
        onDismissRequest = onClose,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    if (isFinished) "Queue Completed" else "WhatsApp Send Queue (${queueState.currentIndex + 1} of $total)",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.headlineSmall
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                    color = palette.whatsapp,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
            }
        },
        text = {
            if (isFinished || currentSummary == null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.received.accent, modifier = Modifier.size(48.dp))
                    Text("All queued reminders processed!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Sent: ${queueState.sentIds.size}  •  Skipped: ${queueState.skippedIds.size}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedText
                    )
                }
            } else {
                val st = currentSummary.student
                val tierColors = if (currentSummary.isCriticalOverdue) palette.critical else palette.delayed
                val tierLabel = if (currentSummary.isCriticalOverdue) "RED • ${currentSummary.monthsPending} MO OVERDUE" else "YELLOW • DUE"
                val msg = Formatters.buildWhatsAppMessage(
                    summary = currentSummary,
                    schoolName = schoolName,
                    selectedMonth = selectedMonth,
                    schoolWhatsAppNumber = schoolWhatsAppNumber,
                    reminderStartDay = reminderStartDay,
                    reminderEndDay = reminderEndDay
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Surface(
                        color = tierColors.container,
                        border = BorderStroke(1.dp, tierColors.border),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(st.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tierColors.onContainer, modifier = Modifier.weight(1f))
                                StatusPill(tierLabel, tierColors.accent, Color.White.copy(alpha = 0.75f))
                            }
                            Text("${st.className} - Sec ${st.section} • Roll ${st.rollNumber} • ${st.parentName}", style = MaterialTheme.typography.bodySmall, color = tierColors.onContainer)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("+${st.countryCode} ${st.mobileNumber}", fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelMedium, color = tierColors.onContainer)
                                MoneyText(currentSummary.totalDue, color = tierColors.accent, fontSize = 15.sp)
                            }
                        }
                    }

                    Text("Preview Message:", style = MaterialTheme.typography.labelMedium, color = palette.mutedText)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (isFinished || currentSummary == null) {
                Button(onClick = onClose, modifier = Modifier.testTag("queue_done_btn")) {
                    Text("Done")
                }
            } else {
                Button(
                    onClick = {
                        openWhatsAppReminder(
                            context = context,
                            summary = currentSummary,
                            schoolName = schoolName,
                            countryCode = countryCode,
                            selectedMonth = selectedMonth,
                            onFallbackMessage = onToastMessage,
                            preferredWhatsAppApp = preferredWhatsAppApp,
                            schoolWhatsAppNumber = schoolWhatsAppNumber,
                            reminderStartDay = reminderStartDay,
                            reminderEndDay = reminderEndDay
                        )
                        onOpenAndAdvance()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.whatsapp, contentColor = Color.White),
                    modifier = Modifier.testTag("queue_send_next_btn")
                ) {
                    Text("Open WhatsApp & Next")
                }
            }
        },
        dismissButton = {
            if (!isFinished) {
                Row {
                    TextButton(onClick = onSkip, modifier = Modifier.testTag("queue_skip_btn")) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Skip")
                    }
                    TextButton(onClick = onClose) { Text("Close") }
                }
            }
        }
    )
}

@Composable
fun SettingsDialog(
    settings: AppSettingsEntity,
    isSyncing: Boolean,
    onDismiss: () -> Unit,
    onSaveSettings: (schoolName: String, countryCode: String, gasUrl: String) -> Unit,
    onPullGas: (schoolName: String, countryCode: String, gasUrl: String) -> Unit,
    onPushGas: (schoolName: String, countryCode: String, gasUrl: String) -> Unit,
    onImportCsv: () -> Unit,
    onExportCsv: () -> Unit,
    onLoadSampleData: () -> Unit,
    onClearAllData: (() -> Unit)? = null,
    onUpdateLogo: ((String) -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
    onSaveReminderPreferences: ((preferredApp: String, schoolWaNumber: String, startDay: Int, endDay: Int) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalLedgerPalette.current
    var schoolName by remember(settings.schoolName) { mutableStateOf(settings.schoolName) }
    var countryCode by remember(settings.defaultCountryCode) { mutableStateOf(settings.defaultCountryCode) }
    var gasUrl by remember(settings.gasWebAppUrl) { mutableStateOf(settings.gasWebAppUrl) }
    var preferredWa by remember(settings.preferredWhatsAppApp) { mutableStateOf(settings.preferredWhatsAppApp) }
    var schoolWaNumber by remember(settings.schoolWhatsAppNumber) { mutableStateOf(settings.schoolWhatsAppNumber) }
    var reminderStartText by remember(settings.reminderStartDay) { mutableStateOf(settings.reminderStartDay.toString()) }
    var reminderEndText by remember(settings.reminderEndDay) { mutableStateOf(settings.reminderEndDay.toString()) }
    var isSavingLogo by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmClearAll by remember { mutableStateOf(false) }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && onUpdateLogo != null) {
            isSavingLogo = true
            scope.launch {
                LogoStorageHelper.saveLogoFromUri(context, uri)
                    .onSuccess { onUpdateLogo(it) }
                isSavingLogo = false
            }
        }
    }

    if (confirmClearAll && onClearAllData != null) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            title = { Text("Clear All School Data?") },
            text = { Text("This deletes all classes, sections, students, fee records, and payment receipts on this device so you can start completely fresh.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClearAll = false
                        onClearAllData()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.critical.accent)
                ) { Text("Clear Everything") }
            },
            dismissButton = { TextButton(onClick = { confirmClearAll = false }) { Text("Cancel") } }
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Load Sample Data?") },
            text = { Text("This replaces all local students, fee records, and payment logs with the optional 24-student sample dataset for testing.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmReset = false
                        onLoadSampleData()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.critical.accent)
                ) { Text("Load Sample") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings & Sync", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onUpdateLogo != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(1.5.dp, palette.gold),
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isSavingLogo) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    } else {
                                        InstitutionLogoImage(
                                            logoPath = settings.activeLogoPath,
                                            contentDescription = "School logo",
                                            modifier = Modifier.fillMaxSize().padding(3.dp)
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Institute Logo", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            logoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        enabled = !isSavingLogo,
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(48.dp).testTag("settings_change_logo_btn")
                                    ) {
                                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Change", style = MaterialTheme.typography.labelMedium)
                                    }
                                    if (settings.activeLogoPath.isNotBlank()) {
                                        TextButton(
                                            onClick = { onUpdateLogo("") },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("Reset", style = MaterialTheme.typography.labelMedium, color = palette.critical.accent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = schoolName,
                    onValueChange = { schoolName = it },
                    label = { Text("School Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_school_name")
                )
                OutlinedTextField(
                    value = countryCode,
                    onValueChange = { countryCode = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("WhatsApp Country Code") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("School WhatsApp & Fee Reminder Window", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Choose which WhatsApp app installed on this phone sends reminders (prefers WhatsApp Business in Auto mode).",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedText
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        AppSettingsEntity.WHATSAPP_AUTO to "Auto",
                        AppSettingsEntity.WHATSAPP_BUSINESS to "WA Business",
                        AppSettingsEntity.WHATSAPP_PERSONAL to "WhatsApp"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = preferredWa.equals(key, ignoreCase = true),
                            onClick = { preferredWa = key },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = schoolWaNumber,
                    onValueChange = { schoolWaNumber = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(16) },
                    label = { Text("School Official WhatsApp No. (optional)") },
                    placeholder = { Text("+91 98XXXXXXXX") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = reminderStartText,
                        onValueChange = { reminderStartText = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Reminder Start Day") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = reminderEndText,
                        onValueChange = { reminderEndText = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Reminder End Day") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Google Apps Script Web App Sync", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = gasUrl,
                    onValueChange = { gasUrl = it },
                    label = { Text("Web App URL (doGet / doPost)") },
                    placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_gas_url")
                )
                Text(
                    "Last sync: ${Formatters.formatDateTime(settings.lastSyncAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalLedgerPalette.current.mutedText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onPullGas(schoolName, countryCode, gasUrl) },
                        enabled = !isSyncing,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isSyncing) CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pull", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onPushGas(schoolName, countryCode, gasUrl) },
                        enabled = !isSyncing,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isSyncing) CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Push", maxLines = 1)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("CSV / Excel Data", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onImportCsv, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import", maxLines = 1)
                    }
                    OutlinedButton(onClick = onExportCsv, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export", maxLines = 1)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (onClearAllData != null) {
                    OutlinedButton(
                        onClick = { confirmClearAll = true },
                        modifier = Modifier.fillMaxWidth().testTag("settings_clear_all_btn"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = LocalLedgerPalette.current.critical.accent),
                        border = BorderStroke(1.dp, LocalLedgerPalette.current.critical.border)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Clear All Data (Start Fresh)")
                    }
                }
                OutlinedButton(
                    onClick = { confirmReset = true },
                    modifier = Modifier.fillMaxWidth().testTag("settings_load_sample_btn")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Load Optional Sample Data")
                }

                if (onSignOut != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        "Signed in as: ${settings.activeUserName.ifBlank { settings.activeUserId }} (${settings.activeUserRole})",
                        style = MaterialTheme.typography.labelSmall,
                        color = LocalLedgerPalette.current.mutedText
                    )
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth().testTag("settings_signout_btn")
                    ) {
                        Text("Sign Out / Switch Account")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveSettings(schoolName, countryCode, gasUrl)
                    onSaveReminderPreferences?.invoke(
                        preferredWa,
                        schoolWaNumber,
                        reminderStartText.toIntOrNull() ?: 5,
                        reminderEndText.toIntOrNull() ?: 10
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("settings_save_btn")
            ) {
                Text("Save Settings")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
