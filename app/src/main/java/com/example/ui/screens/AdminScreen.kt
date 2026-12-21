package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdminUpdateEntity
import com.example.data.AppSettingsEntity
import com.example.data.Formatters
import com.example.data.StaffAccountEntity
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalLedgerPalette

private enum class AdminSubTab {
    STAFF_ACCOUNTS,
    UPDATES
}

@Composable
fun AdminScreen(
    settings: AppSettingsEntity,
    staffAccounts: List<StaffAccountEntity>,
    updateHistory: List<AdminUpdateEntity>,
    onCreateStaff: (fullName: String, role: String, userId: String, password: String) -> Unit,
    onToggleStaffActive: (staffId: Long, isActive: Boolean) -> Unit,
    onResetStaffPassword: (staffId: Long, newPassword: String) -> Unit,
    onDeleteStaff: (staffId: Long) -> Unit,
    onPublishUpdate: (version: String, title: String, releaseNotes: String, forceUpdate: Boolean, bannerMessage: String) -> Unit,
    onClearActiveUpdate: () -> Unit,
    onSignOut: () -> Unit
) {
    val palette = LocalLedgerPalette.current
    val isSchoolAdmin = settings.activeUserRole == AppSettingsEntity.ROLE_ADMIN

    // Role-based guard: only School Admin may manage Principal/Cashier credentials or publish updates
    if (!isSchoolAdmin) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth().widthIn(max = 440.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(palette.critical.container),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.critical.accent, modifier = Modifier.size(30.dp))
                    }
                    Text("School Admin Access Only", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "You are signed in as ${settings.activeUserName} (${settings.activeUserRole}). Only the School Admin can create or reset Principal & Cashier User IDs and passwords or publish system updates.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedText,
                        textAlign = TextAlign.Center
                    )
                    OutlinedButton(onClick = onSignOut, shape = RoundedCornerShape(12.dp)) {
                        Text("Switch Account / Sign Out")
                    }
                }
            }
        }
        return
    }

    var activeSubTab by remember { mutableStateOf(AdminSubTab.STAFF_ACCOUNTS) }
    var showCreateStaffDialog by remember { mutableStateOf(false) }
    var staffForReset by remember { mutableStateOf<StaffAccountEntity?>(null) }
    var staffForDelete by remember { mutableStateOf<StaffAccountEntity?>(null) }

    val principalCount = remember(staffAccounts) { staffAccounts.count { it.role == AppSettingsEntity.ROLE_PRINCIPAL } }
    val cashierCount = remember(staffAccounts) { staffAccounts.count { it.role == AppSettingsEntity.ROLE_CASHIER } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Executive Gradient Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(colors = listOf(palette.heroMid, palette.violet)))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("School Admin Control", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(
                                "Manage Principal/Cashier logins & broadcasts",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier.testTag("admin_signout_btn")
                    ) {
                        Text("Sign Out", maxLines = 1)
                    }
                }
            }
        }

        // Sub-Tab Switcher
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = { activeSubTab = AdminSubTab.STAFF_ACCOUNTS },
                    color = if (activeSubTab == AdminSubTab.STAFF_ACCOUNTS) palette.teal else Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(44.dp).testTag("admin_subtab_staff")
                ) {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.SupervisorAccount,
                            contentDescription = null,
                            tint = if (activeSubTab == AdminSubTab.STAFF_ACCOUNTS) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Principal & Cashier",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (activeSubTab == AdminSubTab.STAFF_ACCOUNTS) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    onClick = { activeSubTab = AdminSubTab.UPDATES },
                    color = if (activeSubTab == AdminSubTab.UPDATES) palette.violet else Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(44.dp).testTag("admin_subtab_updates")
                ) {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = if (activeSubTab == AdminSubTab.UPDATES) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Update Broadcast",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (activeSubTab == AdminSubTab.UPDATES) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (activeSubTab == AdminSubTab.STAFF_ACCOUNTS) {
            // Staff Role Counts
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = palette.violet.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, palette.violet.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Principals", style = MaterialTheme.typography.labelMedium, color = palette.violet)
                            Text("$principalCount", fontFamily = JetBrainsMono, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = palette.violet)
                        }
                    }
                    Surface(
                        color = palette.teal.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, palette.teal.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Cashiers", style = MaterialTheme.typography.labelMedium, color = palette.teal)
                            Text("$cashierCount", fontFamily = JetBrainsMono, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = palette.teal)
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = { showCreateStaffDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.teal, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("create_staff_btn")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Create Principal / Cashier Login", fontWeight = FontWeight.Bold)
                }
            }

            if (staffAccounts.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.SupervisorAccount,
                        title = "No staff accounts yet",
                        subtitle = "Create a Principal or Cashier User ID & Password so they can sign in using your School Code."
                    )
                }
            } else {
                items(staffAccounts, key = { it.id }) { staff ->
                    val isPrincipal = staff.role == AppSettingsEntity.ROLE_PRINCIPAL
                    val accent = if (isPrincipal) palette.violet else palette.teal
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = if (staff.isActive) 0.32f else 0.14f)),
                        modifier = Modifier.fillMaxWidth().testTag("staff_card_${staff.userId}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(accent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (isPrincipal) Icons.Rounded.Shield else Icons.Rounded.Badge,
                                            contentDescription = staff.role,
                                            tint = accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(staff.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            StatusPill(staff.role, accent, accent.copy(alpha = 0.12f), showDot = staff.isActive)
                                        }
                                        Text(
                                            "User ID: ${staff.userId}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = JetBrainsMono,
                                            color = palette.mutedText
                                        )
                                    }
                                }
                                Switch(
                                    checked = staff.isActive,
                                    onCheckedChange = { onToggleStaffActive(staff.id, it) }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (staff.isActive) "Active • Can sign in" else "Disabled • Access blocked",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (staff.isActive) palette.received.accent else palette.critical.accent
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { staffForReset = staff },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Reset PW", style = MaterialTheme.typography.labelMedium)
                                    }
                                    IconButton(onClick = { staffForDelete = staff }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete staff account", tint = palette.critical.accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Update Broadcast Tab
            item {
                var version by remember { mutableStateOf("1.1.0") }
                var title by remember { mutableStateOf("") }
                var releaseNotes by remember { mutableStateOf("") }
                var bannerMessage by remember { mutableStateOf("") }
                var forceUpdate by remember { mutableStateOf(false) }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Publish New Update", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = version,
                                onValueChange = { version = it },
                                label = { Text("Version") },
                                singleLine = true,
                                modifier = Modifier.weight(0.4f).testTag("admin_version_input")
                            )
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = { Text("Update Title") },
                                singleLine = true,
                                modifier = Modifier.weight(0.6f).testTag("admin_title_input")
                            )
                        }
                        OutlinedTextField(
                            value = bannerMessage,
                            onValueChange = { bannerMessage = it },
                            label = { Text("Top Banner Message") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("admin_banner_input")
                        )
                        OutlinedTextField(
                            value = releaseNotes,
                            onValueChange = { releaseNotes = it },
                            label = { Text("Release Notes") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("admin_notes_input")
                        )
                        Surface(
                            color = if (forceUpdate) palette.critical.container else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Force Update (Blocking Modal)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Blocks launch until acknowledged", style = MaterialTheme.typography.bodySmall, color = palette.mutedText)
                                }
                                Switch(checked = forceUpdate, onCheckedChange = { forceUpdate = it })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    onPublishUpdate(version, title, releaseNotes, forceUpdate, bannerMessage)
                                    title = ""
                                    bannerMessage = ""
                                    releaseNotes = ""
                                    forceUpdate = false
                                },
                                enabled = version.isNotBlank() && title.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.violet, contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("admin_publish_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Publish Update")
                            }
                            OutlinedButton(
                                onClick = onClearActiveUpdate,
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.critical.accent)
                            ) {
                                Icon(Icons.Rounded.ClearAll, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Clear")
                            }
                        }
                    }
                }
            }

            item {
                Text("Broadcast History (${updateHistory.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(updateHistory, key = { it.id }) { u ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${u.title} (v${u.version})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (u.isActive) StatusPill("ACTIVE", palette.received.accent, palette.received.container, showDot = true)
                        }
                        if (u.bannerMessage.isNotBlank()) Text(u.bannerMessage, style = MaterialTheme.typography.bodySmall)
                        Text("Published ${Formatters.formatDateTime(u.publishedAt)}", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                    }
                }
            }
        }
    }

    // Create Principal / Cashier Dialog
    if (showCreateStaffDialog) {
        CreateStaffDialog(
            onDismiss = { showCreateStaffDialog = false },
            onConfirm = { name, role, uid, pw ->
                onCreateStaff(name, role, uid, pw)
                showCreateStaffDialog = false
            }
        )
    }

    // Reset Staff Password Dialog
    staffForReset?.let { target ->
        ResetStaffPasswordDialog(
            staff = target,
            onDismiss = { staffForReset = null },
            onConfirm = { newPw ->
                onResetStaffPassword(target.id, newPw)
                staffForReset = null
            }
        )
    }

    // Delete Confirmation Dialog
    staffForDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { staffForDelete = null },
            title = { Text("Delete ${target.role} Account?") },
            text = { Text("Remove '${target.fullName}' (User ID: ${target.userId})? They will no longer be able to sign in.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStaff(target.id)
                        staffForDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.critical.accent)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { staffForDelete = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun CreateStaffDialog(
    onDismiss: () -> Unit,
    onConfirm: (fullName: String, role: String, userId: String, password: String) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(AppSettingsEntity.ROLE_PRINCIPAL) }
    var userId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPw by remember { mutableStateOf("") }
    var showPw by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Staff Login", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = role == AppSettingsEntity.ROLE_PRINCIPAL,
                        onClick = { role = AppSettingsEntity.ROLE_PRINCIPAL },
                        label = { Text("Principal") },
                        modifier = Modifier.testTag("staff_role_principal")
                    )
                    FilterChip(
                        selected = role == AppSettingsEntity.ROLE_CASHIER,
                        onClick = { role = AppSettingsEntity.ROLE_CASHIER },
                        label = { Text("Cashier") },
                        modifier = Modifier.testTag("staff_role_cashier")
                    )
                }
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("staff_fullname_input")
                )
                OutlinedTextField(
                    value = userId,
                    onValueChange = { userId = it.lowercase().replace(" ", "") },
                    label = { Text("User ID (min 3 chars) *") },
                    placeholder = { Text(if (role == AppSettingsEntity.ROLE_PRINCIPAL) "principal01" else "cashier01") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("staff_userid_input")
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password (min 6 chars) *") },
                    visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPw = !showPw }) {
                            Icon(if (showPw) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Toggle password")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("staff_password_input")
                )
                OutlinedTextField(
                    value = confirmPw,
                    onValueChange = { confirmPw = it },
                    label = { Text("Confirm Password *") },
                    visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                    isError = confirmPw.isNotEmpty() && confirmPw != password,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(fullName, role, userId, password) },
                enabled = fullName.isNotBlank() && userId.length >= 3 && password.length >= 6 && password == confirmPw,
                modifier = Modifier.testTag("confirm_create_staff_btn")
            ) { Text("Create Login") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ResetStaffPasswordDialog(
    staff: StaffAccountEntity,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var newPw by remember { mutableStateOf("") }
    var confirmPw by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset Password", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${staff.fullName} (${staff.role}) • User ID: ${staff.userId}", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = newPw,
                    onValueChange = { newPw = it },
                    label = { Text("New Password (min 6 chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPw,
                    onValueChange = { confirmPw = it },
                    label = { Text("Confirm Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    isError = confirmPw.isNotEmpty() && confirmPw != newPw,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(newPw) },
                enabled = newPw.length >= 6 && newPw == confirmPw
            ) { Text("Update Password") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
