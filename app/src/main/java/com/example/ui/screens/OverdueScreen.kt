package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppSettingsEntity
import com.example.data.FeeReminderWindow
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

private enum class ReminderTierFilter {
    ALL,
    RED,
    YELLOW
}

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
    onToastMessage: (String) -> Unit,
    preferredWhatsAppApp: String = AppSettingsEntity.WHATSAPP_AUTO,
    schoolWhatsAppNumber: String = "",
    reminderStartDay: Int = 5,
    reminderEndDay: Int = 10,
    onChangePreferredWhatsApp: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val palette = LocalLedgerPalette.current
    var tierFilter by remember { mutableStateOf(ReminderTierFilter.ALL) }

    val windowStatus = remember(reminderStartDay, reminderEndDay) {
        FeeReminderWindow.evaluate(reminderStartDay, reminderEndDay)
    }

    val allPending = remember(stats.criticalOverdueList, stats.yellowDueList) {
        stats.criticalOverdueList + stats.yellowDueList
    }

    val filteredList = remember(allPending, tierFilter, classFilter, showOnlyChecked) {
        allPending.filter { s ->
            val matchTier = when (tierFilter) {
                ReminderTierFilter.ALL -> true
                ReminderTierFilter.RED -> s.isCriticalOverdue
                ReminderTierFilter.YELLOW -> !s.isCriticalOverdue
            }
            val matchClass = classFilter == "All" || s.student.className == classFilter
            val matchChecked = !showOnlyChecked || s.student.redListSelected
            matchTier && matchClass && matchChecked
        }
    }

    val checkedInFiltered = remember(filteredList) { filteredList.filter { it.student.redListSelected } }
    val totalPendingFiltered = remember(filteredList) { filteredList.sumOf { it.totalDue } }

    val headerGradient = if (windowStatus.isActive) {
        Brush.linearGradient(colors = listOf(Color(0xFFB45309), palette.critical.gradStart, palette.critical.gradEnd))
    } else {
        Brush.linearGradient(colors = listOf(palette.critical.gradStart, palette.critical.gradEnd))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header Band: Monthly Fee Reminder Window + Yellow/Red Summary + Bulk Send Queue
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush = headerGradient)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live 5th-10th Window Badge
                Surface(
                    color = Color.White.copy(alpha = if (windowStatus.isActive) 0.24f else 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("reminder_window_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (windowStatus.isActive) Icons.Rounded.NotificationsActive else Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = Color(0xFFFDE68A),
                            modifier = Modifier.size(18.dp)
                        )
                        val startOrd = FeeReminderWindow.ordinal(windowStatus.startDay)
                        val endOrd = FeeReminderWindow.ordinal(windowStatus.endDay)
                        val statusText = if (windowStatus.isActive) {
                            val leftLabel = if (windowStatus.daysRemaining == 0) "last day today" else "${windowStatus.daysRemaining} day(s) left"
                            "Monthly Reminder Window Active ($startOrd–$endOrd) • $leftLabel"
                        } else {
                            "Monthly Window: $startOrd–$endOrd every month • Next in ${windowStatus.daysUntilNext} day(s)"
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Fee Reminders (Yellow & Red)",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${stats.criticalOverdueList.size} Red • ${stats.yellowDueList.size} Yellow • ${checkedInFiltered.size} selected",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        MoneyText(
                            amount = totalPendingFiltered,
                            color = Color.White,
                            fontSize = 17.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.75f)),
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

                // School WhatsApp Sender Selector (Auto / WA Business / WhatsApp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, tint = Color(0xFFBBF7D0), modifier = Modifier.size(16.dp))
                    Text(
                        text = "Send via:",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f),
                        fontWeight = FontWeight.SemiBold
                    )
                    listOf(
                        AppSettingsEntity.WHATSAPP_AUTO to "Auto (Business first)",
                        AppSettingsEntity.WHATSAPP_BUSINESS to "WA Business",
                        AppSettingsEntity.WHATSAPP_PERSONAL to "WhatsApp"
                    ).forEach { (key, label) ->
                        val selected = preferredWhatsAppApp.equals(key, ignoreCase = true)
                        Surface(
                            onClick = { onChangePreferredWhatsApp(key) },
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.height(48.dp).testTag("wa_sender_${key.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) palette.critical.accent else Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Tier + Class + Checked Filter Chip Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = tierFilter == ReminderTierFilter.ALL,
                onClick = { tierFilter = ReminderTierFilter.ALL },
                label = { Text("All Due (${allPending.size})") },
                modifier = Modifier.testTag("filter_tier_all")
            )
            FilterChip(
                selected = tierFilter == ReminderTierFilter.RED,
                onClick = { tierFilter = ReminderTierFilter.RED },
                label = { Text("Red (${stats.criticalOverdueList.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = palette.critical.container,
                    selectedLabelColor = palette.critical.accent
                ),
                modifier = Modifier.testTag("filter_tier_red")
            )
            FilterChip(
                selected = tierFilter == ReminderTierFilter.YELLOW,
                onClick = { tierFilter = ReminderTierFilter.YELLOW },
                label = { Text("Yellow (${stats.yellowDueList.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = palette.delayed.container,
                    selectedLabelColor = palette.delayed.accent
                ),
                modifier = Modifier.testTag("filter_tier_yellow")
            )
            FilterChip(
                selected = showOnlyChecked,
                onClick = { onShowOnlyCheckedChange(!showOnlyChecked) },
                label = { Text("Checked Only") },
                modifier = Modifier.testTag("filter_checked_only_chip")
            )
            val classes = listOf("All") + allPending.map { it.student.className }.distinct()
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
                title = "All fee dues are clear!",
                subtitle = if (showOnlyChecked) {
                    "No checked students match this filter. Untoggle 'Checked Only' to view excluded records."
                } else {
                    "No Yellow or Red pending students found for ${Formatters.monthLabel(stats.monthKey)}."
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
                        Text("Tier", modifier = Modifier.width(74.dp), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Student & Roll", modifier = Modifier.weight(1.4f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Class/Sec", modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Parent & Mobile", modifier = Modifier.weight(1.4f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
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
                        PendingReminderTableRow(
                            summary = s,
                            onToggle = { onToggleStudentSelected(s.student.id, it) },
                            onWhatsApp = {
                                openWhatsAppReminder(
                                    context = context,
                                    summary = s,
                                    schoolName = schoolName,
                                    countryCode = countryCode,
                                    selectedMonth = stats.monthKey,
                                    onFallbackMessage = onToastMessage,
                                    preferredWhatsAppApp = preferredWhatsAppApp,
                                    schoolWhatsAppNumber = schoolWhatsAppNumber,
                                    reminderStartDay = reminderStartDay,
                                    reminderEndDay = reminderEndDay
                                )
                            },
                            onPay = { onRecordPayment(s.student.id) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        } else {
            // Color-Coded Yellow & Red Cards Layout for Mobile
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredList, key = { it.student.id }) { s ->
                    PendingReminderMobileCard(
                        summary = s,
                        onToggle = { onToggleStudentSelected(s.student.id, it) },
                        onWhatsApp = {
                            openWhatsAppReminder(
                                context = context,
                                summary = s,
                                schoolName = schoolName,
                                countryCode = countryCode,
                                selectedMonth = stats.monthKey,
                                onFallbackMessage = onToastMessage,
                                preferredWhatsAppApp = preferredWhatsAppApp,
                                schoolWhatsAppNumber = schoolWhatsAppNumber,
                                reminderStartDay = reminderStartDay,
                                reminderEndDay = reminderEndDay
                            )
                        },
                        onPay = { onRecordPayment(s.student.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PendingReminderMobileCard(
    summary: StudentLedgerSummary,
    onToggle: (Boolean) -> Unit,
    onWhatsApp: () -> Unit,
    onPay: () -> Unit
) {
    val palette = LocalLedgerPalette.current
    val st = summary.student
    val isRed = summary.isCriticalOverdue
    val tierColors = if (isRed) palette.critical else palette.delayed
    val tierBadge = if (isRed) "RED • ${summary.monthsPending} MO" else "YELLOW • ${summary.monthsPending.coerceAtLeast(1)} MO"

    val borderColor = if (st.redListSelected) tierColors.border else MaterialTheme.colorScheme.outlineVariant
    val bgColor = if (st.redListSelected) {
        tierColors.container.copy(alpha = 0.28f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("overdue_card_${st.id}")
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            // Solid Yellow/Red side stripe for instant scanning
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(tierColors.accent)
            )
            Column(
                modifier = Modifier.weight(1f).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Checkbox(
                        checked = st.redListSelected,
                        onCheckedChange = onToggle,
                        colors = CheckboxDefaults.colors(checkedColor = tierColors.accent),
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
                                label = tierBadge,
                                accent = tierColors.accent,
                                container = tierColors.container,
                                showDot = true
                            )
                        }
                        Text(
                            text = "${st.className} - Sec ${st.section} • Roll No. ${st.rollNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText
                        )
                    }
                    MoneyText(
                        amount = summary.totalDue,
                        color = tierColors.accent,
                        fontSize = 16.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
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
                        text = if (st.redListSelected) "Queued for reminder" else "Skipped from queue",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (st.redListSelected) tierColors.accent else palette.mutedText,
                        fontWeight = FontWeight.Medium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onPay,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(48.dp).testTag("overdue_pay_${st.id}")
                        ) {
                            Text("Pay", style = MaterialTheme.typography.labelLarge)
                        }
                        WhatsAppActionButton(
                            onClick = onWhatsApp,
                            label = "WhatsApp",
                            testTag = "overdue_wa_${st.id}",
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingReminderTableRow(
    summary: StudentLedgerSummary,
    onToggle: (Boolean) -> Unit,
    onWhatsApp: () -> Unit,
    onPay: () -> Unit
) {
    val palette = LocalLedgerPalette.current
    val st = summary.student
    val isRed = summary.isCriticalOverdue
    val tierColors = if (isRed) palette.critical else palette.delayed

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (st.redListSelected) tierColors.container.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = st.redListSelected,
            onCheckedChange = onToggle,
            colors = CheckboxDefaults.colors(checkedColor = tierColors.accent),
            modifier = Modifier.width(48.dp)
        )
        Box(modifier = Modifier.width(74.dp)) {
            StatusPill(
                label = if (isRed) "RED" else "YELLOW",
                accent = tierColors.accent,
                container = tierColors.container,
                showDot = true
            )
        }
        Column(modifier = Modifier.weight(1.4f)) {
            Text(st.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Roll #${st.rollNumber} • ${summary.monthsPending.coerceAtLeast(1)} mo due", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
        }
        Text("${st.className}-${st.section}", modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.bodySmall)
        Column(modifier = Modifier.weight(1.4f)) {
            Text(st.parentName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("+${st.countryCode} ${st.mobileNumber}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMono, color = palette.mutedText)
        }
        MoneyText(summary.totalDue, color = tierColors.accent, fontSize = 14.sp, modifier = Modifier.weight(0.9f))
        Row(modifier = Modifier.width(136.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            WhatsAppActionButton(onClick = onWhatsApp, testTag = "overdue_wa_tbl_${st.id}")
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
