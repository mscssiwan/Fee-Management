package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppSettingsEntity
import com.example.data.ColumnMapping
import com.example.data.CsvHelper
import com.example.data.FeeLedgerRepository
import com.example.data.Formatters
import com.example.data.RawSheetData
import com.example.ui.theme.LocalLedgerPalette

@Composable
fun DataHubDialog(
    settings: AppSettingsEntity,
    isSyncing: Boolean,
    isFetchingSheet: Boolean,
    onDismiss: () -> Unit,
    onPickExcelOrCsv: () -> Unit,
    onDownloadXlsxTemplate: () -> Unit,
    onExportXlsx: () -> Unit,
    onFetchGoogleSheet: (String) -> Unit,
    onPullGas: () -> Unit,
    onPushGas: () -> Unit,
    onToggleAutoSyncOnLogin: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    hasLiveGoogleToken: Boolean = false,
    onConnectGoogleSheet: () -> Unit = {},
    onPushPrivateSheet: () -> Unit = {},
    onPullPrivateSheet: () -> Unit = {},
    onOpenPrivateSheet: (String) -> Unit = {}
) {
    val palette = LocalLedgerPalette.current
    var sheetUrl by remember(settings.googleSheetUrl) { mutableStateOf(settings.googleSheetUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.teal.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = palette.teal, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text("Connect Excel & Google Sheet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Easy 1-tap data transfer", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Card 0: Private Per-School Google Sheet (via Gmail OAuth)
                val hasLinkedSheet = settings.activeGoogleSpreadsheetId.isNotBlank()
                Surface(
                    color = if (hasLinkedSheet) Color(0xFFECFDF5) else Color(0xFFEFF6FF),
                    border = BorderStroke(
                        1.2.dp,
                        if (hasLinkedSheet) palette.received.accent.copy(alpha = 0.55f)
                        else palette.expected.accent.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                Icons.Rounded.Email,
                                contentDescription = null,
                                tint = if (hasLinkedSheet) palette.received.accent else Color(0xFFEA4335),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "My Private Google Sheet (Per-School)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (hasLinkedSheet) palette.received.onContainer else palette.expected.onContainer
                            )
                        }
                        if (hasLinkedSheet) {
                            Text(
                                text = "Linked: ${settings.activeGoogleEmail.ifBlank { "Your Gmail" }}\nLast synced: ${if (settings.lastSyncAt > 0L) Formatters.formatDateTime(settings.lastSyncAt) else "Not synced yet"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.received.onContainer.copy(alpha = 0.9f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = onPushPrivateSheet,
                                    enabled = !isSyncing,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.received.accent, contentColor = Color.White),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("datahub_private_push_btn")
                                ) {
                                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Push", maxLines = 1, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = onPullPrivateSheet,
                                    enabled = !isSyncing,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.expected.accent, contentColor = Color.White),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("datahub_private_pull_btn")
                                ) {
                                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Pull", maxLines = 1, fontWeight = FontWeight.Bold)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (settings.googleSheetUrl.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { onOpenPrivateSheet(settings.googleSheetUrl) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("datahub_open_sheet_btn")
                                    ) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Open Sheet", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                if (!hasLiveGoogleToken) {
                                    OutlinedButton(
                                        onClick = onConnectGoogleSheet,
                                        enabled = !isSyncing,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("datahub_reconnect_gmail_btn")
                                    ) {
                                        Text("Reconnect Gmail", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Connect with Gmail to auto-create a private Google Sheet inside your own Drive. Keeps each school's data completely separate.",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.expected.onContainer.copy(alpha = 0.88f)
                            )
                            Button(
                                onClick = onConnectGoogleSheet,
                                enabled = !isSyncing,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.expected.accent, contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("datahub_connect_gmail_btn")
                            ) {
                                Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Connect Gmail & Auto-Create Sheet", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Card 1: MS Excel (.xlsx) & CSV
                Surface(
                    color = palette.received.container.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, palette.received.border),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, tint = palette.received.accent, modifier = Modifier.size(18.dp))
                            Text("1. MS Excel (.xlsx) or CSV File", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.received.onContainer)
                        }
                        Text(
                            "Upload any existing school fee Excel/CSV file — columns auto-match in the next step.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.received.onContainer.copy(alpha = 0.85f)
                        )
                        Button(
                            onClick = {
                                onDismiss()
                                onPickExcelOrCsv()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.received.accent, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("datahub_pick_excel_btn")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Select Excel (.xlsx) / CSV", fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onDownloadXlsxTemplate,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("datahub_template_btn")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Template", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onExportXlsx,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("datahub_export_xlsx_btn")
                            ) {
                                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Export .xlsx", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }
                }

                // Card 2: Direct Google Sheet Link
                Surface(
                    color = palette.expected.container.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, palette.expected.border),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Link, contentDescription = null, tint = palette.expected.accent, modifier = Modifier.size(18.dp))
                            Text("2. Paste Google Sheet Link", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.expected.onContainer)
                        }
                        Text(
                            "Share sheet as 'Anyone with the link → Viewer', paste link below, and pull instantly.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.expected.onContainer.copy(alpha = 0.85f)
                        )
                        OutlinedTextField(
                            value = sheetUrl,
                            onValueChange = { sheetUrl = it },
                            placeholder = { Text("https://docs.google.com/spreadsheets/d/...") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("datahub_gsheet_url_input")
                        )
                        Button(
                            onClick = { onFetchGoogleSheet(sheetUrl) },
                            enabled = !isFetchingSheet && sheetUrl.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.expected.accent, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("datahub_fetch_gsheet_btn")
                        ) {
                            if (isFetchingSheet) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            } else {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Fetch Google Sheet", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Card 3: One-Login Cloud Auto-Sync (Apps Script Web App)
                Surface(
                    color = palette.delayed.container.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, palette.delayed.border),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = palette.delayed.accent, modifier = Modifier.size(18.dp))
                            Text("3. Optional: Custom Apps Script URL", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.delayed.onContainer)
                        }
                        Text(
                            if (settings.gasWebAppUrl.isNotBlank()) "Custom Web App connected • Last sync: ${Formatters.formatDateTime(settings.lastSyncAt)}"
                            else "No custom URL needed if you use Gmail Sign-In above.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.delayed.onContainer.copy(alpha = 0.85f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-Sync on Sign In", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text("Automatically pull latest cloud data after login", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                            }
                            Switch(
                                checked = settings.autoSyncOnLogin,
                                onCheckedChange = onToggleAutoSyncOnLogin,
                                modifier = Modifier.testTag("datahub_autosync_switch")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onPullGas,
                                enabled = !isSyncing,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Pull Now", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onPushGas,
                                enabled = !isSyncing,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Push Backup", maxLines = 1)
                            }
                        }
                        TextButton(
                            onClick = {
                                onDismiss()
                                onOpenSettings()
                            },
                            modifier = Modifier.align(Alignment.End).height(48.dp)
                        ) {
                            Text("Edit Apps Script URL")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun ColumnMappingDialog(
    rawSheet: RawSheetData,
    availableClasses: List<String>,
    onDismiss: () -> Unit,
    onConfirmImport: (
        mapping: ColumnMapping,
        defaultClass: String,
        defaultSection: String,
        defaultFee: Double
    ) -> Unit
) {
    val palette = LocalLedgerPalette.current
    var mapping by remember(rawSheet) { mutableStateOf(ColumnMapping.autoDetect(rawSheet.headers)) }
    var defaultClass by remember { mutableStateOf(availableClasses.firstOrNull() ?: "Class 5") }
    var defaultSection by remember { mutableStateOf("A") }
    var defaultFeeText by remember { mutableStateOf("2000") }

    val preview = remember(rawSheet, mapping, defaultClass, defaultSection, defaultFeeText) {
        CsvHelper.applyColumnMapping(
            rawSheet,
            mapping,
            defaultClass = defaultClass,
            defaultSection = defaultSection,
            defaultFee = defaultFeeText.toDoubleOrNull() ?: 2000.0
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Map Sheet Columns", fontWeight = FontWeight.Bold)
                Text(
                    "${rawSheet.sourceLabel} • ${rawSheet.rows.size} row(s) found",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Auto-matched columns below. Adjust any dropdown if your Excel/Google Sheet uses different names:",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText
                )

                ColumnPickerRow("Student Name *", rawSheet.headers, mapping.nameCol) { mapping = mapping.copy(nameCol = it) }
                ColumnPickerRow("Admission No.", rawSheet.headers, mapping.admissionCol) { mapping = mapping.copy(admissionCol = it) }
                ColumnPickerRow("Class", rawSheet.headers, mapping.classCol) { mapping = mapping.copy(classCol = it) }
                ColumnPickerRow("Section", rawSheet.headers, mapping.sectionCol) { mapping = mapping.copy(sectionCol = it) }
                ColumnPickerRow("Roll Number", rawSheet.headers, mapping.rollCol) { mapping = mapping.copy(rollCol = it) }
                ColumnPickerRow("Parent / Father", rawSheet.headers, mapping.parentCol) { mapping = mapping.copy(parentCol = it) }
                ColumnPickerRow("Mobile / WhatsApp", rawSheet.headers, mapping.mobileCol) { mapping = mapping.copy(mobileCol = it) }
                ColumnPickerRow("Monthly Fee", rawSheet.headers, mapping.feeCol) { mapping = mapping.copy(feeCol = it) }
                ColumnPickerRow("Amount Paid", rawSheet.headers, mapping.paidCol) { mapping = mapping.copy(paidCol = it) }
                ColumnPickerRow("Pending / Due", rawSheet.headers, mapping.dueCol) { mapping = mapping.copy(dueCol = it) }
                ColumnPickerRow("Payer Type", rawSheet.headers, mapping.payerTypeCol) { mapping = mapping.copy(payerTypeCol = it) }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Fallback defaults (if column missing in sheet)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = defaultClass,
                        onValueChange = { defaultClass = it },
                        label = { Text("Class") },
                        singleLine = true,
                        modifier = Modifier.weight(1.1f)
                    )
                    OutlinedTextField(
                        value = defaultSection,
                        onValueChange = { defaultSection = it.uppercase().take(3) },
                        label = { Text("Sec") },
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                    OutlinedTextField(
                        value = defaultFeeText,
                        onValueChange = { defaultFeeText = it.filter { c -> c.isDigit() } },
                        label = { Text("Fee ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    "Preview (${preview.validRows.size} ready${if (preview.skippedRows > 0) ", ${preview.skippedRows} skipped" else ""}):",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.teal
                )
                preview.validRows.take(4).forEach { row ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                "${row.name} • ${row.className}-${row.section} (Roll ${row.rollNumber})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "Parent: ${row.parentName} • Mob: ${row.mobileNumber} • Fee: ${Formatters.inr(row.monthlyFee)} • Paid: ${Formatters.inr(row.paidAmount)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmImport(
                        mapping,
                        defaultClass.ifBlank { "Class 1" },
                        defaultSection.ifBlank { "A" },
                        defaultFeeText.toDoubleOrNull() ?: 2000.0
                    )
                },
                enabled = mapping.nameCol >= 0 && preview.validRows.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = palette.teal, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_mapped_import_btn")
            ) {
                Text("Transfer ${preview.validRows.size} Students")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColumnPickerRow(
    label: String,
    headers: List<String>,
    selectedCol: Int,
    onSelect: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedText = if (selectedCol in headers.indices) "${headers[selectedCol]} (Col ${selectedCol + 1})" else "— Not in sheet —"

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = selectedText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodySmall,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("— Not in sheet (use default) —") },
                onClick = {
                    onSelect(-1)
                    expanded = false
                }
            )
            headers.forEachIndexed { idx, h ->
                DropdownMenuItem(
                    text = { Text("$h (Column ${idx + 1})") },
                    onClick = {
                        onSelect(idx)
                        expanded = false
                    }
                )
            }
        }
    }
}

private data class DraftStudentRow(
    val id: Int,
    var name: String = "",
    var admissionNumber: String = "",
    var parent: String = "",
    var mobile: String = "",
    var roll: String = "",
    var fee: String = ""
)

@Composable
fun BulkAddStudentsDialog(
    className: String,
    section: String,
    defaultMonthlyFee: Double,
    startingRollNumber: Int,
    onDismiss: () -> Unit,
    onSaveAll: (List<FeeLedgerRepository.BulkStudentInput>) -> Unit
) {
    val palette = LocalLedgerPalette.current
    val feeDefaultStr = defaultMonthlyFee.toInt().toString()
    val rows = remember {
        mutableStateListOf(
            DraftStudentRow(1, roll = "$startingRollNumber", fee = feeDefaultStr),
            DraftStudentRow(2, roll = "${startingRollNumber + 1}", fee = feeDefaultStr),
            DraftStudentRow(3, roll = "${startingRollNumber + 2}", fee = feeDefaultStr)
        )
    }
    var nextId by remember { mutableStateOf(4) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Bulk Add Students", fontWeight = FontWeight.Bold)
                Text(
                    "$className-$section • Default Fee ${Formatters.inr(defaultMonthlyFee)}/mo",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.teal
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Type multiple students rapidly like an Excel sheet — leave blank rows empty and they will be skipped.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText
                )

                rows.forEachIndexed { idx, row ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Student #${idx + 1}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = palette.expected.accent)
                                if (rows.size > 1) {
                                    IconButton(onClick = { rows.removeAt(idx) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove row", tint = palette.critical.accent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = row.name,
                                    onValueChange = { rows[idx] = row.copy(name = it) },
                                    label = { Text("Name *") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.4f)
                                )
                                OutlinedTextField(
                                    value = row.roll,
                                    onValueChange = { rows[idx] = row.copy(roll = it) },
                                    label = { Text("Roll") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.6f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = row.parent,
                                    onValueChange = { rows[idx] = row.copy(parent = it) },
                                    label = { Text("Parent Name") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.1f)
                                )
                                OutlinedTextField(
                                    value = row.mobile,
                                    onValueChange = { rows[idx] = row.copy(mobile = it.filter { c -> c.isDigit() }.take(10)) },
                                    label = { Text("Mobile") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = row.admissionNumber,
                                    onValueChange = { rows[idx] = row.copy(admissionNumber = it.uppercase()) },
                                    label = { Text("Adm No.") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = row.fee,
                                    onValueChange = { rows[idx] = row.copy(fee = it.filter { c -> c.isDigit() || c == '.' }) },
                                    label = { Text("Monthly Fee (₹)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        val nextRoll = startingRollNumber + rows.size
                        rows.add(DraftStudentRow(nextId++, roll = "$nextRoll", fee = feeDefaultStr))
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bulk_add_row_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Another Student Row")
                }
            }
        },
        confirmButton = {
            val readyCount = rows.count { it.name.isNotBlank() }
            Button(
                onClick = {
                    val inputs = rows.filter { it.name.isNotBlank() }.map {
                        FeeLedgerRepository.BulkStudentInput(
                            name = it.name,
                            parentName = it.parent,
                            mobile = it.mobile,
                            rollNumber = it.roll,
                            monthlyFee = it.fee.toDoubleOrNull() ?: defaultMonthlyFee,
                            admissionNumber = it.admissionNumber
                        )
                    }
                    onSaveAll(inputs)
                    onDismiss()
                },
                enabled = readyCount > 0,
                colors = ButtonDefaults.buttonColors(containerColor = palette.teal, contentColor = Color.White),
                modifier = Modifier.testTag("bulk_save_all_btn")
            ) {
                Text("Save $readyCount Student(s)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
