package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ClassBreakdown
import com.example.data.FeeReminderWindow
import com.example.data.Formatters
import com.example.data.MonthlyDashboardStats
import com.example.data.PaymentWithStudent
import com.example.data.SampleDataProvider
import com.example.data.StudentLedgerSummary
import com.example.ui.DashboardDrilldown
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MoneyText
import com.example.ui.components.MonthSelectorStrip
import com.example.ui.components.StatusPill
import com.example.ui.components.WhatsAppActionButton
import com.example.ui.components.openWhatsAppReminder
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalLedgerPalette
import com.example.ui.theme.SemanticCardColors

@Composable
fun DashboardScreen(
    stats: MonthlyDashboardStats,
    schoolName: String,
    countryCode: String,
    drilldown: DashboardDrilldown,
    isWideScreen: Boolean,
    onSelectMonth: (String) -> Unit,
    onOpenDrilldown: (DashboardDrilldown) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenOverdueTab: () -> Unit,
    onRecordPaymentClick: (Long?) -> Unit,
    onAddFeeClick: (Long?, String?) -> Unit,
    onDeletePayment: (Long) -> Unit,
    onToastMessage: (String) -> Unit,
    onOpenDataHub: () -> Unit = {},
    onOpenClassesTab: () -> Unit = {},
    reminderStartDay: Int = 5,
    reminderEndDay: Int = 10
) {
    when (drilldown) {
        DashboardDrilldown.None -> DashboardOverview(
            stats = stats,
            isWideScreen = isWideScreen,
            onSelectMonth = onSelectMonth,
            onOpenDrilldown = onOpenDrilldown,
            onOpenOverdueTab = onOpenOverdueTab,
            onRecordPaymentClick = { onRecordPaymentClick(null) },
            onAddFeeClick = { onAddFeeClick(null, null) },
            onOpenDataHub = onOpenDataHub,
            onOpenClassesTab = onOpenClassesTab,
            reminderStartDay = reminderStartDay,
            reminderEndDay = reminderEndDay
        )

        DashboardDrilldown.ClassBreakdownView -> ClassBreakdownDrilldownScreen(
            stats = stats,
            onBack = onNavigateBack,
            onSelectClass = { onOpenDrilldown(DashboardDrilldown.ClassStudents(it)) },
            onAddClassFee = { onAddFeeClick(null, it) }
        )

        is DashboardDrilldown.ClassStudents -> {
            val breakdown = stats.classBreakdowns.find { it.className == drilldown.className }
            ClassStudentsDrilldownScreen(
                breakdown = breakdown,
                monthKey = stats.monthKey,
                schoolName = schoolName,
                countryCode = countryCode,
                onBack = onNavigateBack,
                onStudentClick = { onOpenDrilldown(DashboardDrilldown.StudentDetail(it)) },
                onRecordPayment = { onRecordPaymentClick(it) },
                onAddClassFee = { onAddFeeClick(null, drilldown.className) },
                onToastMessage = onToastMessage
            )
        }

        DashboardDrilldown.PaidReceipts -> PaidReceiptsDrilldownScreen(
            monthKey = stats.monthKey,
            totalReceived = stats.totalReceived,
            payments = stats.monthPayments,
            onBack = onNavigateBack,
            onStudentClick = { onOpenDrilldown(DashboardDrilldown.StudentDetail(it)) },
            onDeletePayment = onDeletePayment
        )

        DashboardDrilldown.DelayedRegular -> DelayedRegularDrilldownScreen(
            monthKey = stats.monthKey,
            delayedList = stats.delayedRegularList,
            schoolName = schoolName,
            countryCode = countryCode,
            onBack = onNavigateBack,
            onStudentClick = { onOpenDrilldown(DashboardDrilldown.StudentDetail(it)) },
            onRecordPayment = { onRecordPaymentClick(it) },
            onToastMessage = onToastMessage
        )

        is DashboardDrilldown.StudentDetail -> {
            val summary = stats.allSummaries.find { it.student.id == drilldown.studentId }
            StudentDetailScreen(
                summary = summary,
                monthKey = stats.monthKey,
                schoolName = schoolName,
                countryCode = countryCode,
                onBack = onNavigateBack,
                onRecordPayment = { onRecordPaymentClick(it) },
                onAddFee = { onAddFeeClick(it, null) },
                onDeletePayment = onDeletePayment,
                onToastMessage = onToastMessage
            )
        }
    }
}

@Composable
private fun DashboardOverview(
    stats: MonthlyDashboardStats,
    isWideScreen: Boolean,
    onSelectMonth: (String) -> Unit,
    onOpenDrilldown: (DashboardDrilldown) -> Unit,
    onOpenOverdueTab: () -> Unit,
    onRecordPaymentClick: () -> Unit,
    onAddFeeClick: () -> Unit,
    onOpenDataHub: () -> Unit = {},
    onOpenClassesTab: () -> Unit = {},
    reminderStartDay: Int = 5,
    reminderEndDay: Int = 10
) {
    val palette = LocalLedgerPalette.current
    val months = SampleDataProvider.availableMonths
    val reminderWindow = androidx.compose.runtime.remember(reminderStartDay, reminderEndDay) {
        FeeReminderWindow.evaluate(reminderStartDay, reminderEndDay)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Month Selector + Hero Collection Banner
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MonthSelectorStrip(
                    months = months,
                    selectedMonth = stats.monthKey,
                    onSelectMonth = onSelectMonth
                )

                // Sleek colorful Executive Hero Summary Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                colors = listOf(palette.heroStart, palette.heroMid, palette.teal)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${Formatters.monthLabel(stats.monthKey)} Collection",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                MoneyText(
                                    amount = stats.totalReceived,
                                    color = Color.White,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "of ${Formatters.inr(stats.totalExpected)} expected • ${stats.allSummaries.size} students",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "${stats.collectionPercentage}%",
                                        fontFamily = JetBrainsMono,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFDE68A)
                                    )
                                    Text(
                                        text = "COLLECTED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { stats.collectionPercentage / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = Color(0xFFFBBF24),
                            trackColor = Color.White.copy(alpha = 0.22f),
                            strokeCap = StrokeCap.Round
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${stats.paidStudentCount} Paid • ${stats.delayedRegularList.size} Delayed • ${stats.criticalOverdueList.size} Red-List",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            Text(
                                text = "Due: ${Formatters.inr(stats.totalDueAll)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFECACA)
                            )
                        }
                    }
                }

                // Monthly Fee Reminder Window Banner (5th–10th of every month)
                val startOrd = FeeReminderWindow.ordinal(reminderWindow.startDay)
                val endOrd = FeeReminderWindow.ordinal(reminderWindow.endDay)
                val pendingTotal = stats.criticalOverdueAmount + stats.yellowDueAmount
                val pendingCount = stats.criticalOverdueList.size + stats.yellowDueList.size
                Surface(
                    onClick = onOpenOverdueTab,
                    color = if (reminderWindow.isActive) Color(0xFFFFFBEB) else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        width = if (reminderWindow.isActive) 1.5.dp else 1.dp,
                        color = if (reminderWindow.isActive) Color(0xFFD97706) else palette.delayed.border
                    ),
                    shadowElevation = if (reminderWindow.isActive) 3.dp else 1.dp,
                    modifier = Modifier.fillMaxWidth().testTag("dashboard_reminder_window_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (reminderWindow.isActive) Color(0xFFD97706) else palette.delayed.container),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = if (reminderWindow.isActive) Color.White else palette.delayed.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (reminderWindow.isActive) {
                                    "Fee Reminder Active ($startOrd–$endOrd)"
                                } else {
                                    "Fee Reminder Window: $startOrd–$endOrd Monthly"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (reminderWindow.isActive) Color(0xFF92400E) else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (pendingCount > 0) {
                                    "${stats.criticalOverdueList.size} Red • ${stats.yellowDueList.size} Yellow • ${Formatters.inr(pendingTotal)} due"
                                } else {
                                    "All student fees are clear this month"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.mutedText
                            )
                        }
                        Surface(
                            color = palette.whatsapp,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (reminderWindow.isActive) "Remind" else "Open",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Quick Setup Strip: Connect Excel/Google Sheet OR Manage Classes & Sections
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenDataHub,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.teal.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.teal),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("dashboard_datahub_btn")
                    ) {
                        Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Excel / Sheet", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenClassesTab,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.violet.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.violet),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("dashboard_classes_btn")
                    ) {
                        Icon(Icons.Rounded.Class, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Classes Setup", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }

        // 4 Color-Coded Gradient Dashboard Cards
        item {
            val expectedCard: @Composable (Modifier) -> Unit = { m ->
                KpiBucketCard(
                    title = "Total Expected",
                    amount = stats.totalExpected,
                    subtitle = "${stats.classes.size} classes • Class breakdown",
                    badgeText = Formatters.monthLabel(stats.monthKey),
                    icon = Icons.Rounded.AccountBalanceWallet,
                    colors = palette.expected,
                    onClick = { onOpenDrilldown(DashboardDrilldown.ClassBreakdownView) },
                    testTag = "kpi_expected_card",
                    modifier = m
                )
            }
            val receivedCard: @Composable (Modifier) -> Unit = { m ->
                KpiBucketCard(
                    title = "Amount Received",
                    amount = stats.totalReceived,
                    subtitle = "${stats.paidStudentCount} paid • ${stats.monthPayments.size} receipts",
                    badgeText = "${stats.collectionPercentage}%",
                    icon = Icons.Rounded.CheckCircle,
                    colors = palette.received,
                    progress = stats.collectionPercentage / 100f,
                    onClick = { onOpenDrilldown(DashboardDrilldown.PaidReceipts) },
                    testTag = "kpi_received_card",
                    modifier = m
                )
            }
            val delayedCard: @Composable (Modifier) -> Unit = { m ->
                KpiBucketCard(
                    title = "Delayed Regular",
                    amount = stats.delayedRegularAmount,
                    subtitle = "${stats.delayedRegularList.size} regular • Current mo due",
                    badgeText = "${stats.delayedRegularList.size} Late",
                    icon = Icons.Rounded.Schedule,
                    colors = palette.delayed,
                    onClick = { onOpenDrilldown(DashboardDrilldown.DelayedRegular) },
                    testTag = "kpi_delayed_card",
                    modifier = m
                )
            }
            val criticalCard: @Composable (Modifier) -> Unit = { m ->
                val checkedCount = stats.criticalOverdueList.count { it.student.redListSelected }
                KpiBucketCard(
                    title = "Critical Overdue (2+ Mo)",
                    amount = stats.criticalOverdueAmount,
                    subtitle = "${stats.criticalOverdueList.size} red-list • $checkedCount queued",
                    badgeText = "URGENT",
                    icon = Icons.Rounded.Warning,
                    colors = palette.critical,
                    onClick = onOpenOverdueTab,
                    testTag = "kpi_critical_card",
                    modifier = m
                )
            }

            if (isWideScreen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    expectedCard(Modifier.weight(1f))
                    receivedCard(Modifier.weight(1f))
                    delayedCard(Modifier.weight(1f))
                    criticalCard(Modifier.weight(1f))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        expectedCard(Modifier.weight(1f))
                        receivedCard(Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        delayedCard(Modifier.weight(1f))
                        criticalCard(Modifier.weight(1f))
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRecordPaymentClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.expected.accent,
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("quick_record_payment_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Record Payment", fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Button(
                    onClick = onAddFeeClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.violet,
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("quick_add_fee_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add Fee / Fine", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }

        // Class-wise Collection Snapshot
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Class-wise Collection",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "View All",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenDrilldown(DashboardDrilldown.ClassBreakdownView) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("view_all_classes_link")
                )
            }
        }

        items(stats.classBreakdowns.take(if (isWideScreen) 12 else 6), key = { it.className }) { breakdown ->
            ClassCollectionRowCard(
                breakdown = breakdown,
                onClick = { onOpenDrilldown(DashboardDrilldown.ClassStudents(breakdown.className)) }
            )
        }

        // Recent Receipts Preview
        if (stats.monthPayments.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Receipts (${Formatters.monthLabel(stats.monthKey)})",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "See All",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.received.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenDrilldown(DashboardDrilldown.PaidReceipts) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            items(stats.monthPayments.take(4), key = { "rec_${it.payment.id}" }) { pws ->
                ReceiptMiniCard(
                    item = pws,
                    onClick = { onOpenDrilldown(DashboardDrilldown.StudentDetail(pws.student.id)) }
                )
            }
        }
    }
}

@Composable
private fun KpiBucketCard(
    title: String,
    amount: Double,
    subtitle: String,
    badgeText: String,
    icon: ImageVector,
    colors: SemanticCardColors,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    progress: Float? = null
) {
    Surface(
        onClick = onClick,
        modifier = modifier.testTag(testTag),
        color = Color.Transparent,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = androidx.compose.ui.graphics.Brush.linearGradient(
                        colors = listOf(colors.gradStart, colors.gradEnd)
                    ),
                    shape = RoundedCornerShape(18.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            maxLines = 1
                        )
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White.copy(alpha = 0.92f),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                MoneyText(
                    amount = amount,
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )

                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.28f),
                        strokeCap = StrokeCap.Round
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Open $title",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ClassCollectionRowCard(
    breakdown: ClassBreakdown,
    onClick: () -> Unit
) {
    val palette = LocalLedgerPalette.current
    val classNum = Regex("""\d+""").find(breakdown.className)?.value?.toIntOrNull() ?: breakdown.className.hashCode()
    val jewelColor = palette.classJewels[kotlin.math.abs(classNum) % palette.classJewels.size]

    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, jewelColor.copy(alpha = 0.2f)),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("class_row_${breakdown.className}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(jewelColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = breakdown.className,
                            tint = jewelColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = breakdown.className,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${breakdown.studentCount} students • ${(breakdown.collectionRatio * 100).toInt()}% paid",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (breakdown.delayedCount > 0) {
                        StatusPill(
                            label = "${breakdown.delayedCount} late",
                            accent = palette.delayed.accent,
                            container = palette.delayed.container,
                            showDot = true
                        )
                    }
                    if (breakdown.criticalCount > 0) {
                        StatusPill(
                            label = "${breakdown.criticalCount} red",
                            accent = palette.critical.accent,
                            container = palette.critical.container,
                            showDot = true
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { breakdown.collectionRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = jewelColor,
                trackColor = jewelColor.copy(alpha = 0.14f),
                strokeCap = StrokeCap.Round
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Received: ${Formatters.inr(breakdown.receivedAmount)} / ${Formatters.inr(breakdown.expectedAmount)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.mutedText,
                    fontFamily = JetBrainsMono
                )
                Text(
                    text = "Due: ${Formatters.inr(breakdown.dueAmount)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (breakdown.dueAmount > 0) palette.critical.accent else palette.received.accent,
                    fontWeight = FontWeight.Bold,
                    fontFamily = JetBrainsMono
                )
            }
        }
    }
}

@Composable
private fun ReceiptMiniCard(
    item: PaymentWithStudent,
    onClick: () -> Unit
) {
    val palette = LocalLedgerPalette.current
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(palette.received.container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = "Receipt",
                    tint = palette.received.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.student.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.student.className}-${item.student.section} • ${item.payment.receiptNo} • ${item.payment.mode}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                MoneyText(amount = item.payment.amount, color = palette.received.accent, fontSize = 14.sp)
                Text(
                    text = Formatters.formatDate(item.payment.paidDate),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedText
                )
            }
        }
    }
}

@Composable
private fun DrilldownTopHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("drilldown_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = LocalLedgerPalette.current.mutedText, maxLines = 1)
                }
                trailing?.invoke()
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun ClassBreakdownDrilldownScreen(
    stats: MonthlyDashboardStats,
    onBack: () -> Unit,
    onSelectClass: (String) -> Unit,
    onAddClassFee: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        DrilldownTopHeader(
            title = "Class-wise Expected Breakdown",
            subtitle = "${Formatters.monthLabel(stats.monthKey)} • Total Expected ${Formatters.inr(stats.totalExpected)}",
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(stats.classBreakdowns, key = { it.className }) { breakdown ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ClassCollectionRowCard(
                        breakdown = breakdown,
                        onClick = { onSelectClass(breakdown.className) }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        androidx.compose.material3.TextButton(
                            onClick = { onAddClassFee(breakdown.className) }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add fee to ${breakdown.className}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassStudentsDrilldownScreen(
    breakdown: ClassBreakdown?,
    monthKey: String,
    schoolName: String,
    countryCode: String,
    onBack: () -> Unit,
    onStudentClick: (Long) -> Unit,
    onRecordPayment: (Long) -> Unit,
    onAddClassFee: () -> Unit,
    onToastMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalLedgerPalette.current
    Column(modifier = Modifier.fillMaxSize()) {
        DrilldownTopHeader(
            title = breakdown?.className ?: "Class Students",
            subtitle = breakdown?.let { "${it.studentCount} students • Due ${Formatters.inr(it.dueAmount)}" } ?: "",
            onBack = onBack,
            trailing = {
                IconButton(onClick = onAddClassFee) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_fee))
                }
            }
        )
        if (breakdown == null || breakdown.students.isEmpty()) {
            EmptyStatePanel(Icons.Rounded.School, "No students in this class", "Add students via Ledger or CSV import.")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(breakdown.students, key = { it.student.id }) { s ->
                    val statusColors = when {
                        s.isCriticalOverdue -> palette.critical to "${s.monthsPending}M OVERDUE"
                        s.isDelayedRegular -> palette.delayed to "DELAYED"
                        else -> palette.received to "PAID"
                    }
                    Surface(
                        onClick = { onStudentClick(s.student.id) },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.student.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Sec ${s.student.section} • Roll ${s.student.rollNumber} • ${s.student.parentName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedText
                                    )
                                }
                                StatusPill(statusColors.second, statusColors.first.accent, statusColors.first.container)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Paid (${Formatters.monthLabel(monthKey)}): ${Formatters.inr(s.selectedMonthPaid)}", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                                    Text("Total Due: ${Formatters.inr(s.totalDue)}", style = MaterialTheme.typography.titleSmall, fontFamily = JetBrainsMono, color = if (s.totalDue > 0) statusColors.first.accent else palette.received.accent)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (s.totalDue > 0) {
                                        WhatsAppActionButton(
                                            onClick = {
                                                openWhatsAppReminder(context, s, schoolName, countryCode, monthKey, onToastMessage)
                                            }
                                        )
                                        Button(
                                            onClick = { onRecordPayment(s.student.id) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text("Pay", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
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
private fun PaidReceiptsDrilldownScreen(
    monthKey: String,
    totalReceived: Double,
    payments: List<PaymentWithStudent>,
    onBack: () -> Unit,
    onStudentClick: (Long) -> Unit,
    onDeletePayment: (Long) -> Unit
) {
    val palette = LocalLedgerPalette.current
    Column(modifier = Modifier.fillMaxSize()) {
        DrilldownTopHeader(
            title = "Received Payments & Receipts",
            subtitle = "${Formatters.monthLabel(monthKey)} • ${Formatters.inr(totalReceived)} (${payments.size} receipts)",
            onBack = onBack
        )
        if (payments.isEmpty()) {
            EmptyStatePanel(Icons.Rounded.ReceiptLong, "No payments recorded", "Record a payment for ${Formatters.monthLabel(monthKey)} to see receipts here.")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(payments, key = { it.payment.id }) { pws ->
                    Surface(
                        onClick = { onStudentClick(pws.student.id) },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.received.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(pws.student.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    StatusPill(pws.payment.mode, palette.received.accent, palette.received.container)
                                }
                                Text(
                                    "${pws.student.className}-${pws.student.section} • Roll ${pws.student.rollNumber}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedText
                                )
                                Text(
                                    "${pws.payment.receiptNo} • ${Formatters.formatDate(pws.payment.paidDate)}${if (pws.payment.referenceNote.isNotBlank()) " • ${pws.payment.referenceNote}" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mutedText
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                MoneyText(pws.payment.amount, color = palette.received.accent, fontSize = 16.sp)
                                IconButton(onClick = { onDeletePayment(pws.payment.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Undo payment",
                                        tint = palette.mutedText,
                                        modifier = Modifier.size(18.dp)
                                    )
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
private fun DelayedRegularDrilldownScreen(
    monthKey: String,
    delayedList: List<StudentLedgerSummary>,
    schoolName: String,
    countryCode: String,
    onBack: () -> Unit,
    onStudentClick: (Long) -> Unit,
    onRecordPayment: (Long) -> Unit,
    onToastMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalLedgerPalette.current
    Column(modifier = Modifier.fillMaxSize()) {
        DrilldownTopHeader(
            title = "Delayed Regular Payers",
            subtitle = "${Formatters.monthLabel(monthKey)} • ${delayedList.size} students pending current month",
            onBack = onBack
        )
        if (delayedList.isEmpty()) {
            EmptyStatePanel(Icons.Rounded.CheckCircle, "All regular payers cleared", "No delayed regular payers for ${Formatters.monthLabel(monthKey)}.")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(delayedList, key = { it.student.id }) { s ->
                    Surface(
                        onClick = { onStudentClick(s.student.id) },
                        color = palette.delayed.container,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.delayed.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.student.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.delayed.onContainer)
                                    Text(
                                        "${s.student.className}-${s.student.section} • Roll ${s.student.rollNumber} • Parent: ${s.student.parentName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.delayed.onContainer.copy(alpha = 0.85f)
                                    )
                                }
                                MoneyText(s.totalDue, color = palette.delayed.accent, fontSize = 17.sp)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("+${s.student.countryCode} ${s.student.mobileNumber}", style = MaterialTheme.typography.labelMedium, fontFamily = JetBrainsMono, color = palette.delayed.onContainer)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WhatsAppActionButton(
                                        onClick = {
                                            openWhatsAppReminder(context, s, schoolName, countryCode, monthKey, onToastMessage)
                                        },
                                        label = "Remind"
                                    )
                                    Button(
                                        onClick = { onRecordPayment(s.student.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.delayed.accent),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Pay", color = Color.White)
                                    }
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
private fun StudentDetailScreen(
    summary: StudentLedgerSummary?,
    monthKey: String,
    schoolName: String,
    countryCode: String,
    onBack: () -> Unit,
    onRecordPayment: (Long) -> Unit,
    onAddFee: (Long) -> Unit,
    onDeletePayment: (Long) -> Unit,
    onToastMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalLedgerPalette.current
    Column(modifier = Modifier.fillMaxSize()) {
        DrilldownTopHeader(
            title = summary?.student?.name ?: "Student Ledger",
            subtitle = summary?.let { "${it.student.className} - Sec ${it.student.section} • Roll ${it.student.rollNumber}" } ?: "",
            onBack = onBack
        )
        if (summary == null) {
            EmptyStatePanel(Icons.Rounded.School, "Student not found", "This student may have been removed or reset.")
            return
        }
        val st = summary.student
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                val colorSet = when {
                    summary.isCriticalOverdue -> palette.critical
                    summary.isDelayedRegular -> palette.delayed
                    else -> palette.received
                }
                Surface(
                    color = colorSet.container,
                    border = BorderStroke(1.dp, colorSet.border),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Parent / Guardian", style = MaterialTheme.typography.labelMedium, color = colorSet.onContainer.copy(alpha = 0.75f))
                                Text(st.parentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colorSet.onContainer)
                                Text("+${st.countryCode} ${st.mobileNumber}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMono, color = colorSet.onContainer)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Cumulative Due", style = MaterialTheme.typography.labelMedium, color = colorSet.onContainer.copy(alpha = 0.75f))
                                MoneyText(summary.totalDue, color = colorSet.accent, fontSize = 22.sp)
                                StatusPill(
                                    label = if (summary.monthsPending > 0) "${summary.monthsPending} mo pending" else "CLEARED",
                                    accent = colorSet.accent,
                                    container = Color.White.copy(alpha = 0.7f)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onRecordPayment(st.id) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Record Payment")
                            }
                            OutlinedButton(
                                onClick = { onAddFee(st.id) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Add Fee/Fine")
                            }
                        }
                        if (summary.totalDue > 0) {
                            WhatsAppActionButton(
                                onClick = {
                                    openWhatsAppReminder(context, summary, schoolName, countryCode, monthKey, onToastMessage)
                                },
                                label = "Send WhatsApp Fee Reminder",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                Text("Fee Charges (${summary.allFees.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(summary.allFees, key = { "fee_${it.id}" }) { f ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(f.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("${Formatters.monthLabel(f.monthKey)} • ${f.category} • Due ${f.dueDate}", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                        }
                        MoneyText(f.amount, fontSize = 15.sp)
                    }
                }
            }

            item {
                Text("Payment History (${summary.allPayments.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(summary.allPayments, key = { "pay_${it.id}" }) { p ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.received.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${p.receiptNo} • ${p.mode}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("${Formatters.monthLabel(p.monthKey)} • ${Formatters.formatDate(p.paidDate)} ${p.referenceNote}", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                        }
                        MoneyText(p.amount, color = palette.received.accent, fontSize = 15.sp)
                        IconButton(onClick = { onDeletePayment(p.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Undo payment", tint = palette.mutedText, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
