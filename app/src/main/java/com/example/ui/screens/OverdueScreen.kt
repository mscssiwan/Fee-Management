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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Formatters
import com.example.data.MonthlyDashboardStats
import com.example.data.StudentLedgerSummary
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MoneyText
import com.example.ui.components.StatusPill
import com.example.ui.components.WhatsAppActionButton
import com.example.ui.components.openWhatsAppReminder
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalLedgerPalette

@Composable
fun OverdueScreen(
    stats: MonthlyDashboardStats,
    schoolName: String,
    countryCode: String,
    classFilter: String,
    showOnlyChecked: Boolean,
    isWideScreen: Boolean,
    onClassFilterChange: (String) -> Unit,
    onShowOnlyCheckedChange: (Boolean) -> Unit,
    onToggleStudentSelected: (Long, Boolean) -> Unit,
    onSetBatchSelected: (List<Long>, Boolean) -> Unit,
    onStartSendQueue: (List<StudentLedgerSummary>) -> Unit,
    onRecordPayment: (Long) -> Unit,
    onToastMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalLedgerPalette.current

    val filteredList = remember(stats.criticalOverdueList, classFilter, showOnlyChecked) {
        stats.criticalOverdueList.filter { s ->
            val matchClass = classFilter == "All" || s.student.className == classFilter
            val matchChecked = !showOnlyChecked || s.student.redListSelected
            matchClass && matchChecked
        }
    }

    val checkedInFiltered = remember(filteredList) { filteredList.filter { it.student.redListSelected } }
    val totalOverdueFiltered = remember(filteredList) { filteredList.sumOf { it.totalDue } }

    Column(modifier = Modifier.fillMaxSize()) {
        // Rich Crimson-to-Rose Gradient Summary Header Band
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = androidx.compose.ui.graphics.Brush.linearGradient(
                        colors = listOf(palette.critical.gradStart, palette.critical.gradEnd)
                    )
                )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Critical Overdue (2+ Months)",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${filteredList.size} students • ${checkedInFiltered.size} ticked for WhatsApp alerts",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        MoneyText(
                            amount = totalOverdueFiltered,
                            color = Color.White,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Action Row: Send Queue + Bulk Check/Uncheck
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onStartSendQueue(filteredList) },
                        enabled = checkedInFiltered.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.whatsapp,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("start_send_queue_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlaylistPlay,
                            contentDescription = stringResource(R.string.cd_send_queue),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Send Queue (${checkedInFiltered.size})", fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            val allSelected = filteredList.isNotEmpty() && filteredList.all { it.student.redListSelected }
                            onSetBatchSelected(filteredList.map { it.student.id }, !allSelected)
                        },
                        enabled = filteredList.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("toggle_all_redlist_btn")
                    ) {
                        val allSelected = filteredList.isNotEmpty() && filteredList.all { it.student.redListSelected }
                        Text(
                            if (allSelected) "Untick All" else "Tick All",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Filter Chip Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = showOnlyChecked,
                onClick = { onShowOnlyCheckedChange(!showOnlyChecked) },
                label = { Text("Checked Only") },
                modifier = Modifier.testTag("filter_checked_only_chip")
            )
            val classes = listOf("All") + stats.criticalOverdueList.map { it.student.className }.distinct()
            classes.forEach { cls ->
                FilterChip(
                    selected = classFilter == cls,
                    onClick = { onClassFilterChange(cls) },
                    label = { Text(cls) }
                )
            }
        }

        if (filteredList.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.CheckCircle,
                title = "No critical overdue students",
                subtitle = if (showOnlyChecked) {
                    "No checked students match this filter. Untoggle 'Checked Only' to view excluded records."
                } else {
                    "No student has 2 or more pending months for ${Formatters.monthLabel(stats.monthKey)}."
                }
            )
        } else if (isWideScreen) {
            // Dense Table Layout for Tablet / PC width
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Sel", modifier = Modifier.width(48.dp), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Student & Roll", modifier = Modifier.weight(1.4f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Class/Sec", modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Parent & Mobile", modifier = Modifier.weight(1.4f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Months", modifier = Modifier.weight(0.6f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Due Amount", modifier = Modifier.weight(0.9f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Actions", modifier = Modifier.width(136.dp), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(filteredList, key = { it.student.id }) { s ->
                        OverdueTableRow(
                            summary = s,
                            onToggle = { onToggleStudentSelected(s.student.id, it) },
                            onWhatsApp = {
                                openWhatsAppReminder(context, s, schoolName, countryCode, stats.monthKey, onToastMessage)
                            },
                            onPay = { onRecordPayment(s.student.id) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        } else {
            // Stacked Cards Layout for Mobile
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredList, key = { it.student.id }) { s ->
                    OverdueMobileCard(
                        summary = s,
                        onToggle = { onToggleStudentSelected(s.student.id, it) },
                        onWhatsApp = {
                            openWhatsAppReminder(context, s, schoolName, countryCode, stats.monthKey, onToastMessage)
                        },
                        onPay = { onRecordPayment(s.student.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun OverdueMobileCard(
    summary: StudentLedgerSummary,
    onToggle: (Boolean) -> Unit,
    onWhatsApp: () -> Unit,
    onPay: () -> Unit
) {
    val palette = LocalLedgerPalette.current
    val st = summary.student
    val borderColor = if (st.redListSelected) palette.critical.border else MaterialTheme.colorScheme.outlineVariant
    val bgColor = if (st.redListSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("overdue_card_${st.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Checkbox(
                    checked = st.redListSelected,
                    onCheckedChange = onToggle,
                    colors = CheckboxDefaults.colors(checkedColor = palette.critical.accent),
                    modifier = Modifier.testTag("overdue_checkbox_${st.id}")
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = st.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        StatusPill(
                            label = "${summary.monthsPending} MO",
                            accent = palette.critical.accent,
                            container = palette.critical.container
                        )
                    }
                    Text(
                        text = "${st.className} - Sec ${st.section} • Roll ${st.rollNumber}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText
                    )
                }
                MoneyText(
                    amount = summary.totalDue,
                    color = palette.critical.accent,
                    fontSize = 16.sp
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Parent: ${st.parentName}",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(13.dp), tint = palette.mutedText)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "+${st.countryCode} ${st.mobileNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMono,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (st.redListSelected) "Included in alert queue" else "Excluded from bulk queue",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (st.redListSelected) palette.critical.accent else palette.mutedText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onPay,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("overdue_pay_${st.id}")
                    ) {
                        Text("Pay", style = MaterialTheme.typography.labelLarge)
                    }
                    WhatsAppActionButton(
                        onClick = onWhatsApp,
                        label = "WhatsApp",
                        testTag = "overdue_wa_${st.id}"
                    )
                }
            }
        }
    }
}

@Composable
private fun OverdueTableRow(
    summary: StudentLedgerSummary,
    onToggle: (Boolean) -> Unit,
    onWhatsApp: () -> Unit,
    onPay: () -> Unit
) {
    val palette = LocalLedgerPalette.current
    val st = summary.student
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (st.redListSelected) MaterialTheme.colorScheme.surface
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = st.redListSelected,
            onCheckedChange = onToggle,
            colors = CheckboxDefaults.colors(checkedColor = palette.critical.accent),
            modifier = Modifier.width(48.dp)
        )
        Column(modifier = Modifier.weight(1.4f)) {
            Text(st.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Roll #${st.rollNumber}", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
        }
        Text("${st.className}-${st.section}", modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.bodySmall)
        Column(modifier = Modifier.weight(1.4f)) {
            Text(st.parentName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("+${st.countryCode} ${st.mobileNumber}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMono, color = palette.mutedText)
        }
        Text("${summary.monthsPending} mo", modifier = Modifier.weight(0.6f), style = MaterialTheme.typography.labelLarge, color = palette.critical.accent)
        MoneyText(summary.totalDue, color = palette.critical.accent, fontSize = 14.sp, modifier = Modifier.weight(0.9f))
        Row(modifier = Modifier.width(136.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            WhatsAppActionButton(onClick = onWhatsApp, testTag = "overdue_wa_tbl_${st.id}")
            OutlinedButton(
                onClick = onPay,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("Pay", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
