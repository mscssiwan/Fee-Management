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
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.AdminUpdateEntity
import com.example.data.AppSettingsEntity
import com.example.data.Formatters
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalLedgerPalette

@Composable
fun AdminScreen(
    settings: AppSettingsEntity,
    isUnlocked: Boolean,
    updateHistory: List<AdminUpdateEntity>,
    onSetupPin: (String) -> Unit,
    onUnlock: (String) -> Unit,
    onLock: () -> Unit,
    onPublishUpdate: (version: String, title: String, releaseNotes: String, forceUpdate: Boolean, bannerMessage: String) -> Unit,
    onClearActiveUpdate: () -> Unit
) {
    val palette = LocalLedgerPalette.current
    val hasPinConfigured = settings.adminPinHash.isNotBlank()

    if (!isUnlocked) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            var pinInput by remember { mutableStateOf("") }
            var confirmPinInput by remember { mutableStateOf("") }
            var showPin by remember { mutableStateOf(false) }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    colors = listOf(palette.heroMid, palette.violet)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Protected Admin Console",
                            tint = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Text(
                        text = if (hasPinConfigured) "Admin Update Console" else "Set Up Admin PIN / Token",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = if (hasPinConfigured) {
                            "Enter your configured Admin PIN or token to publish app updates, release banners, or mandatory update notices."
                        } else {
                            "No secret is hardcoded in this app. Create your own Admin PIN/token (min. 4 characters), stored securely as a salted SHA-256 hash on device."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedText
                    )

                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it },
                        label = { Text(if (hasPinConfigured) "Admin PIN / Token" else "Create Admin PIN / Token") },
                        singleLine = true,
                        visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPin = !showPin }) {
                                Icon(
                                    if (showPin) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle visibility"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_pin_input")
                    )

                    if (!hasPinConfigured) {
                        OutlinedTextField(
                            value = confirmPinInput,
                            onValueChange = { confirmPinInput = it },
                            label = { Text("Confirm PIN / Token") },
                            singleLine = true,
                            visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_confirm_pin_input")
                        )
                    }

                    Button(
                        onClick = {
                            if (hasPinConfigured) {
                                onUnlock(pinInput)
                                pinInput = ""
                            } else if (pinInput.trim().length >= 4 && pinInput == confirmPinInput) {
                                onSetupPin(pinInput)
                                pinInput = ""
                                confirmPinInput = ""
                            }
                        },
                        enabled = if (hasPinConfigured) pinInput.length >= 4 else pinInput.trim().length >= 4 && pinInput == confirmPinInput,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_unlock_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (hasPinConfigured) "Unlock Admin Tab" else "Save PIN & Unlock")
                    }
                }
            }
        }
        return
    }

    // Unlocked Admin Broadcast Editor
    var version by remember { mutableStateOf("1.1.0") }
    var title by remember { mutableStateOf("") }
    var releaseNotes by remember { mutableStateOf("") }
    var bannerMessage by remember { mutableStateOf("") }
    var forceUpdate by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            colors = listOf(palette.heroMid, palette.violet)
                        )
                    )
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
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                "Admin Broadcast Console",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = androidx.compose.ui.graphics.Color.White
                            )
                            Text(
                                "Publish top banner or force-update dialog",
                                style = MaterialTheme.typography.bodySmall,
                                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onLock,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = androidx.compose.ui.graphics.Color.White),
                        modifier = Modifier.testTag("admin_lock_btn")
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Lock")
                    }
                }
            }
        }

        item {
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
                            placeholder = { Text("1.2.0") },
                            singleLine = true,
                            modifier = Modifier.weight(0.4f).testTag("admin_version_input")
                        )
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Update Title") },
                            placeholder = { Text("Term-3 Fee Notice") },
                            singleLine = true,
                            modifier = Modifier.weight(0.6f).testTag("admin_title_input")
                        )
                    }

                    OutlinedTextField(
                        value = bannerMessage,
                        onValueChange = { bannerMessage = it },
                        label = { Text("Top Banner Message") },
                        placeholder = { Text("Short announcement shown to all users on launch") },
                        singleLine = false,
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("admin_banner_input")
                    )

                    OutlinedTextField(
                        value = releaseNotes,
                        onValueChange = { releaseNotes = it },
                        label = { Text("Release Notes") },
                        placeholder = { Text("Details of new features, fee policy updates, or bug fixes...") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("admin_notes_input")
                    )

                    Surface(
                        color = if (forceUpdate) palette.critical.container else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (forceUpdate) palette.critical.border else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Force Update (Blocking Modal)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (forceUpdate) palette.critical.onContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Shows a non-dismissible dialog on launch until acknowledged",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (forceUpdate) palette.critical.onContainer.copy(alpha = 0.8f) else palette.mutedText
                                )
                            }
                            Switch(
                                checked = forceUpdate,
                                onCheckedChange = { forceUpdate = it },
                                modifier = Modifier.testTag("admin_force_update_switch")
                            )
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
                            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_publish_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Publish Update")
                        }
                        OutlinedButton(
                            onClick = onClearActiveUpdate,
                            modifier = Modifier.height(48.dp).testTag("admin_clear_banner_btn"),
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
            Text(
                text = "Broadcast History (${updateHistory.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(updateHistory, key = { it.id }) { u ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (u.isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${u.title} (v${u.version})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (u.forceUpdate) {
                                StatusPill("FORCE", palette.critical.accent, palette.critical.container)
                            }
                            if (u.isActive) {
                                StatusPill("ACTIVE", palette.received.accent, palette.received.container)
                            }
                        }
                    }
                    if (u.bannerMessage.isNotBlank()) {
                        Text(u.bannerMessage, style = MaterialTheme.typography.bodySmall)
                    }
                    if (u.releaseNotes.isNotBlank()) {
                        Text(u.releaseNotes, style = MaterialTheme.typography.bodySmall, color = palette.mutedText)
                    }
                    Text(
                        "Published ${Formatters.formatDateTime(u.publishedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedText
                    )
                }
            }
        }
    }
}
